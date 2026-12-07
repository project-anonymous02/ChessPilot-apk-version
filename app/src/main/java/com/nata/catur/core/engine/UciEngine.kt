package com.nata.catur.core.engine

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.move.MoveList
import com.nata.catur.core.analysis.CandidateCategories
import com.nata.catur.core.analysis.EngineCandidate
import com.nata.catur.core.fen.FenValidation
import com.nata.catur.core.fen.FenValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs the unmodified Stockfish.js 19.0.1 lite single-thread WASM worker inside a
 * local WebView. The only engine boundary is the standard line-oriented UCI protocol.
 * No native executable, network engine, or remote inference service is used at runtime.
 */
class UciEngine(context: Context) {
    private val mutex = Mutex()
    private val output = Channel<String>(Channel.UNLIMITED)
    private val runtimeReady = CompletableDeferred<Unit>()
    private val destroyed = AtomicBoolean(false)
    private var initialized = false
    private var poisoned = false

    val webView: WebView = WebView(context).apply {
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()

        settings.javaScriptEnabled = true
        settings.domStorageEnabled = false
        settings.databaseEnabled = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.allowFileAccessFromFileURLs = false
        settings.allowUniversalAccessFromFileURLs = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.setSupportZoom(false)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.safeBrowsingEnabled = true
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        setBackgroundColor(AndroidColor.TRANSPARENT)

        addJavascriptInterface(EngineBridge(), "CaturBridge")
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
                val uri = request.url
                if (uri.scheme != "https" || uri.host != WebViewAssetLoader.DEFAULT_DOMAIN) {
                    return blockedResponse(403, "External resource blocked")
                }
                return assetLoader.shouldInterceptRequest(uri)
                    ?: blockedResponse(404, "Local asset not found")
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return request.url.scheme != "https" ||
                    request.url.host != WebViewAssetLoader.DEFAULT_DOMAIN ||
                    !request.url.path.orEmpty().startsWith("/assets/engine/")
            }
        }
        loadUrl(ENTRY_URL)
    }

    inner class EngineBridge {
        @JavascriptInterface
        fun onRuntimeReady() {
            runtimeReady.complete(Unit)
        }

        @JavascriptInterface
        fun onEngineLine(line: String) {
            output.trySend(line)
        }

        @JavascriptInterface
        fun onRuntimeError(message: String) {
            val error = IllegalStateException("Stockfish WASM runtime: $message")
            if (!runtimeReady.completeExceptionally(error)) {
                output.trySend(ERROR_PREFIX + message)
            }
        }
    }

    suspend fun start() = withContext(Dispatchers.IO) {
        mutex.withLock {
            check(!destroyed.get()) { "Engine WebView has been destroyed" }
            check(!poisoned) { "Engine search was interrupted and could not be recovered; restart the app" }
            if (initialized) return@withLock

            try {
                withTimeout(RUNTIME_TIMEOUT_MS) { runtimeReady.await() }
            } catch (timeout: TimeoutCancellationException) {
                throw IllegalStateException("Timed out loading the local Stockfish WASM worker", timeout)
            }
            send("uci")
            awaitLine("uciok", UCI_TIMEOUT_MS)
            // This lite-single build is intrinsically single-threaded; Threads has no effect.
            send("setoption name Hash value 32")
            send("isready")
            awaitLine("readyok", UCI_TIMEOUT_MS)
            initialized = true
        }
    }

    suspend fun analyse(fen: String, depth: Int = 14): List<EngineCandidate> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val canonical = when (val checked = FenValidator.validate(fen)) {
                    is FenValidation.Invalid -> throw IllegalArgumentException(checked.reason)
                    is FenValidation.Valid -> checked.canonicalFen
                }
                check(initialized && !destroyed.get() && !poisoned) { "Stockfish WASM is not ready or requires restart" }

                val board = Board().apply { loadFromFen(canonical) }
                val legalUci = board.legalMoves().map { it.toString() }.toSet()
                if (legalUci.isEmpty()) return@withLock emptyList()

                send("setoption name MultiPV value 4")
                send("position fen $canonical")
                send("go depth ${depth.coerceIn(1, 24)}")

                val latest = mutableMapOf<Int, ParsedUciInfo>()
                try {
                    withTimeout(ANALYSIS_TIMEOUT_MS) {
                        while (true) {
                            val line = output.receive()
                            if (line.startsWith(ERROR_PREFIX)) {
                                throw IllegalStateException(line.removePrefix(ERROR_PREFIX))
                            }
                            if (line.startsWith("info ")) {
                                UciProtocolParser.parseInfo(line)?.let { latest[it.rank] = it }
                            }
                            if (line.startsWith("bestmove ")) break
                        }
                    }
                } catch (cancelled: CancellationException) {
                    // Stop and drain the terminal bestmove so the next search cannot
                    // consume stale output from an interrupted analysis.
                    val recovered = withContext(NonCancellable) {
                        runCatching {
                            send("stop")
                            withTimeoutOrNull(STOP_DRAIN_TIMEOUT_MS) {
                                while (true) {
                                    val line = output.receive()
                                    if (line.startsWith("bestmove ")) return@withTimeoutOrNull true
                                    if (line.startsWith(ERROR_PREFIX)) return@withTimeoutOrNull false
                                }
                                false
                            } ?: false
                        }.getOrDefault(false)
                    }
                    if (!recovered) {
                        poisoned = true
                        withContext(NonCancellable + Dispatchers.Main.immediate) {
                            runCatching { webView.evaluateJavascript("window.CaturUci && window.CaturUci.terminate()", null) }
                        }
                    }
                    if (cancelled is TimeoutCancellationException) {
                        throw IllegalStateException("Stockfish WASM analysis timed out", cancelled)
                    }
                    throw cancelled
                }

                latest.toSortedMap().mapNotNull { (rank, info) ->
                    val uci = info.pv.firstOrNull() ?: return@mapNotNull null
                    if (uci !in legalUci || uci.length !in 4..5) return@mapNotNull null
                    val san = runCatching {
                        MoveList(canonical).apply { loadFromText(uci) }.toSanArray().firstOrNull()
                    }.getOrNull() ?: return@mapNotNull null
                    EngineCandidate(
                        rank = rank,
                        from = uci.substring(0, 2),
                        to = uci.substring(2, 4),
                        uci = uci,
                        san = san,
                        categoryPercent = 0,
                        evaluation = info.score,
                        depth = info.depth,
                        isLegal = true
                    )
                }.let(CandidateCategories::mapRanks)
            }
        }

    suspend fun close() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (destroyed.compareAndSet(false, true)) {
                if (initialized) runCatching { send("quit") }
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    runCatching { webView.evaluateJavascript("window.CaturUci && window.CaturUci.terminate()", null) }
                    runCatching { webView.stopLoading() }
                    runCatching { webView.removeJavascriptInterface("CaturBridge") }
                    runCatching { webView.destroy() }
                }
                initialized = false
                output.close()
            }
        }
    }

    private suspend fun send(command: String) {
        check(!destroyed.get() || command == "quit") { "Engine is closed" }
        val encoded = JSONObject.quote(command)
        withContext(Dispatchers.Main.immediate) {
            check(Looper.myLooper() == Looper.getMainLooper())
            webView.evaluateJavascript(
                "try { if (window.CaturUci) { window.CaturUci.send($encoded); } else { window.CaturBridge.onRuntimeError('UCI bridge is unavailable'); } } catch (error) { window.CaturBridge.onRuntimeError(String(error)); }",
                null
            )
        }
    }

    private suspend fun awaitLine(expected: String, timeoutMs: Long) {
        try {
            withTimeout(timeoutMs) {
                while (true) {
                    val line = output.receive()
                    if (line == expected) return@withTimeout
                    if (line.startsWith(ERROR_PREFIX)) {
                        throw IllegalStateException(line.removePrefix(ERROR_PREFIX))
                    }
                    if (line.startsWith("Error")) throw IllegalStateException("Stockfish: $line")
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            throw IllegalStateException("Timed out waiting for UCI response: $expected", timeout)
        }
    }

    private fun blockedResponse(code: Int, message: String) = WebResourceResponse(
        "text/plain",
        "utf-8",
        code,
        message,
        mapOf("Cache-Control" to "no-store", "X-Content-Type-Options" to "nosniff"),
        ByteArrayInputStream(ByteArray(0))
    )

    companion object {
        private const val ENTRY_URL = "https://appassets.androidplatform.net/assets/engine/index.html"
        private const val ERROR_PREFIX = "__CATUR_ENGINE_ERROR__:"
        private const val RUNTIME_TIMEOUT_MS = 30_000L
        private const val UCI_TIMEOUT_MS = 15_000L
        private const val ANALYSIS_TIMEOUT_MS = 45_000L
        private const val STOP_DRAIN_TIMEOUT_MS = 5_000L
    }
}

internal data class ParsedUciInfo(
    val rank: Int,
    val depth: Int,
    val score: String,
    val pv: List<String>
)

internal object UciProtocolParser {
    fun parseInfo(line: String): ParsedUciInfo? {
        val tokens = line.trim().split(' ').filter(String::isNotBlank)
        if (tokens.firstOrNull() != "info") return null

        fun value(key: String): String? {
            val index = tokens.indexOf(key)
            return tokens.getOrNull(index + 1).takeIf { index >= 0 }
        }

        val depth = value("depth")?.toIntOrNull() ?: return null
        val rank = value("multipv")?.toIntOrNull() ?: 1
        if (rank !in 1..4) return null

        val scoreIndex = tokens.indexOf("score")
        if (scoreIndex < 0) return null
        val scoreType = tokens.getOrNull(scoreIndex + 1) ?: return null
        val scoreValue = tokens.getOrNull(scoreIndex + 2) ?: return null
        if (scoreType != "cp" && scoreType != "mate") return null

        val pvIndex = tokens.indexOf("pv")
        if (pvIndex < 0) return null
        val pv = tokens.drop(pvIndex + 1).takeWhile(::isUciMove)
        if (pv.isEmpty()) return null

        return ParsedUciInfo(rank, depth, "$scoreType $scoreValue", pv)
    }

    private fun isUciMove(token: String): Boolean {
        if (token.length !in 4..5) return false
        return token[0] in 'a'..'h' && token[1] in '1'..'8' &&
            token[2] in 'a'..'h' && token[3] in '1'..'8' &&
            (token.length == 4 || token[4] in "qrbn")
    }
}
