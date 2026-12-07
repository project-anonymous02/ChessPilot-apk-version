package com.nata.catur

import com.nata.catur.MainActivity

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertTextContains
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

        composeRule.waitUntil(timeoutMillis = 30_000) {
            val status = nodeText("catur_status")
            status.contains("Analisis selesai") ||
                status.contains("Engine belum siap") ||
                status.contains("FEN ditolak") ||
                status.startsWith("NO_TEXT_PROPERTY")
        }

        val finalStatus = nodeText("catur_status")
        assertTrue("Analysis did not complete successfully. Actual status: $finalStatus", finalStatus.contains("Analisis selesai"))
    }

    private fun nodeText(tag: String): String {
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config.getOrNull(SemanticsProperties.Text)
            ?.joinToString(" ") { it.text }
            ?: "NO_TEXT_PROPERTY: ${node.config}"
    }
}
