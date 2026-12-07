package com.nata.catur.core.engine

import android.content.Context
import android.os.Build
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.move.MoveList
import com.nata.catur.core.analysis.CandidateCategories
import com.nata.catur.core.analysis.EngineCandidate
import com.nata.catur.core.fen.FenValidation
import com.nata.catur.core.fen.FenValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStreamReader
import java.io.BufferedReader
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** Owns exactly one local UCI process. All blocking process I/O is serialized on Dispatchers.IO. */
class UciEngine(private val context: Context) {
    private val mutex = Mutex()
    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var readerThread: Thread? = null
    private val output = LinkedBlockingQueue<String>()
    private var engineDirectory: File? = null

    suspend fun start() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (process?.isAlive == true) return@withLock
            val abi = Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" }
                ?: throw UnsupportedOperationException("Stockfish Lite 19 ARM64 binary is required on this device")
            val dir = File(context.filesDir, "catur-engine/$abi").apply { mkdirs() }
            val assetDir = "stockfish/$abi"
            val names = context.assets.list(assetDir)?.toList().orEmpty()
            if ("stockfish" !in names) throw FileNotFoundException("Missing verified Stockfish 19 executable at assets/$assetDir/stockfish")
            names.forEach { name -> context.assets.open("$assetDir/$name").use { input -> File(dir, name).outputStream().use(input::copyTo) } }
            val executable = File(dir, "stockfish")
            if (!executable.setExecutable(true, true) && !executable.canExecute()) throw IllegalStateException("Cannot mark engine executable")
            engineDirectory = dir
            output.clear()
            process = ProcessBuilder(executable.absolutePath).directory(dir).redirectErrorStream(true).start()
            writer = process!!.outputStream().bufferedWriter()
            readerThread = Thread({
                runCatching { BufferedReader(InputStreamReader(process!!.inputStream)).useLines { lines -> lines.forEach { output.offer(it) } } }
            }, "Catur-UCI-reader").apply { isDaemon = true; start() }
            send("uci")
            awaitLine("uciok", 15)
            send("setoption name Threads value 1")
            send("setoption name Hash value 32")
            send("isready")
            awaitLine("readyok", 15)
        }
    }

    suspend fun analyse(fen: String, depth: Int = 14): List<EngineCandidate> = withContext(Dispatchers.IO) {
        mutex.withLock {
            when (val checked = FenValidator.validate(fen)) {
                is FenValidation.Invalid -> throw IllegalArgumentException(checked.reason)
                is FenValidation.Valid -> Unit
            }
            if (process?.isAlive != true) throw IllegalStateException("Engine is not running")
            val canonical = (FenValidator.validate(fen) as FenValidation.Valid).canonicalFen
            val board = Board().apply { loadFromFen(canonical) }
            val legalUci = board.legalMoves().map { it.toString() }.toSet()
            if (legalUci.isEmpty()) return@withLock emptyList()
            send("setoption name MultiPV value 4")
            send("position fen $canonical")
            send("go depth ${depth.coerceIn(1, 24)}")
            val latest = mutableMapOf<Int, Info>()
            while (true) {
                val line = output.poll(45, TimeUnit.SECONDS) ?: run { send("stop"); throw IllegalStateException("Timed out waiting for Stockfish") }
                if (line.startsWith("info ")) parseInfo(line)?.let { latest[it.rank] = it }
                if (line.startsWith("bestmove ")) break
            }
            latest.toSortedMap().mapNotNull { (_, info) ->
                val uci = info.pv.firstOrNull() ?: return@mapNotNull null
                if (uci !in legalUci || uci.length !in 4..5) return@mapNotNull null
                val moveList = MoveList(canonical).apply { loadFromText(uci) }
                val san = moveList.toSanArray().firstOrNull() ?: return@mapNotNull null
                EngineCandidate(uci.substring(0, 2), uci.substring(2, 4), uci, san, 0, info.score, info.depth, true)
            }.let(CandidateCategories::mapRanks)
        }
    }

    suspend fun stop() = withContext(Dispatchers.IO) { mutex.withLock { if (process?.isAlive == true) { send("stop"); send("isready"); runCatching { awaitLine("readyok", 3) } } } }

    suspend fun close() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val p = process
            if (p != null && p.isAlive) {
                runCatching { send("quit") }
                if (!p.waitFor(2, TimeUnit.SECONDS)) p.destroy()
                if (p.isAlive) p.destroyForcibly()
            }
            process = null; writer = null; readerThread = null; output.clear(); engineDirectory = null
        }
    }

    private fun send(command: String) { writer?.apply { write(command); newLine(); flush() } ?: error("UCI input is closed") }
    private fun awaitLine(expected: String, timeoutSeconds: Long) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds)
        while (System.nanoTime() < deadline) {
            val line = output.poll(250, TimeUnit.MILLISECONDS) ?: continue
            if (line == expected) return
            if (line.startsWith("Error")) throw IllegalStateException("Stockfish: $line")
        }
        throw IllegalStateException("UCI handshake timed out waiting for $expected")
    }
    private data class Info(val rank: Int, val depth: Int, val score: String, val pv: List<String>)
    private fun parseInfo(line: String): Info? {
        val tokens = line.split(Regex("\\s+"))
        fun value(key: String): String? = tokens.indexOf(key).takeIf { it >= 0 && it + 1 < tokens.size }?.let { tokens[it + 1] }
        val depth = value("depth")?.toIntOrNull() ?: return null
        val rank = value("multipv")?.toIntOrNull() ?: 1
        val scoreIndex = tokens.indexOf("score")
        if (scoreIndex < 0 || scoreIndex + 2 >= tokens.size) return null
        val score = "${tokens[scoreIndex + 1]} ${tokens[scoreIndex + 2]}"
        val pvIndex = tokens.indexOf("pv")
        val pv = if (pvIndex >= 0) tokens.drop(pvIndex + 1).takeWhile { it.matches(Regex("[a-h][1-8][a-h][1-8][qrbn]?")) } else emptyList()
        return Info(rank, depth, score, pv)
    }
}
