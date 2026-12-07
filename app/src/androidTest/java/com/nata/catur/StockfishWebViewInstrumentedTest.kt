package com.nata.catur

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.fetchSemanticsNode
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Exercises the real app WebView, local WebViewAssetLoader URLs, worker, WASM binary,
 * UCI handshake and repeated searches on an Android runtime (not a mocked Worker).
 */
class StockfishWebViewInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bundledStockfishCompletesRepeatedUciSearches() {
        runAnalysisCycle()
        runAnalysisCycle()
    }

    @Test
    fun editingFenImmediatelyClearsPreviousCandidates() {
        runAnalysisCycle()
        assertTrue(composeRule.onAllNodesWithTag("catur_candidate").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("catur_fen").performTextReplacement("invalid-fen")
        composeRule.onAllNodesWithTag("catur_candidate").assertCountEquals(0)
        composeRule.onNodeWithTag("catur_status").assertTextContains("FEN berubah")
    }

    private fun runAnalysisCycle() {
        composeRule.onNodeWithTag("catur_analyze").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            val button = nodeText("catur_analyze")
            val status = nodeText("catur_status")
            button.contains("PROCESSING") ||
                status.contains("FEN valid.") ||
                status.contains("Menyiapkan Stockfish")
        }

        composeRule.waitUntil(timeoutMillis = 60_000) {
            val status = nodeText("catur_status")
            status.contains("Analisis selesai") ||
                status.contains("Engine belum siap") ||
                status.contains("FEN ditolak")
        }

        composeRule.onNodeWithTag("catur_status")
            .assertTextContains("Analisis selesai")
    }

    private fun nodeText(tag: String): String = runCatching {
        composeRule.onNodeWithTag(tag).fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString(" ") { it.text }
    }.getOrDefault("")
}
