package com.nata.catur

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CaturScreen() }
    }
}

private data class Arrow(val from: String, val to: String, val label: String, val color: Color)

@Composable
private fun CaturScreen() {
    val labels = listOf("100%", "86%", "67%", "45%")
    var selected by remember { mutableStateOf(0) }
    var fen by remember { mutableStateOf("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1") }
    val board = remember(fen) { fen.substringBefore(' ').split('/') }
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF10151D)) {
            Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("CATUR", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("LOCAL CHESS ANALYSIS · NATA", color = Color(0xFF9BA8B8), fontSize = 10.sp)
                    }
                    Surface(color = Color(0xFF1E2937), shape = RoundedCornerShape(20.dp)) {
                        Text("ENGINE OFFLINE", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Color(0xFFB6C3D2), fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    labels.forEachIndexed { index, label ->
                        val active = selected == index
                        Surface(onClick = { selected = index }, modifier = Modifier.weight(1f), color = if (active) Color(0xFF315C50) else Color(0xFF202A36), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("PV ${index + 1}", color = Color(0xFFAAB7C5), fontSize = 9.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                ChessBoard(board, emptyList(), Modifier.fillMaxWidth())
                Spacer(Modifier.height(18.dp))
                Surface(color = Color(0xFF1B2430), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("ANALYSIS STATUS", color = Color(0xFF9BA8B8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Stockfish 19 belum dipasang", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("FEN input dan detector akan diaktifkan setelah model serta engine tervalidasi.", color = Color(0xFF9BA8B8), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = fen, onValueChange = { fen = it }, modifier = Modifier.fillMaxWidth(), label = { Text("FEN position") }, singleLine = true)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { /* wired to validated analysis in the next implementation stage */ }, modifier = Modifier.weight(1f), enabled = false) { Text("ANALYZE") }
                    OutlinedButton(onClick = { fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1" }) { Text("RESET") }
                }
                Spacer(Modifier.height(10.dp))
                Text("Candidate labels are ranking categories, not win probabilities. Arrows are passive and never move pieces.", color = Color(0xFF8291A2), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun ChessBoard(rows: List<String>, arrows: List<Arrow>, modifier: Modifier = Modifier) {
    val pieceGlyph = mapOf('K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙", 'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟")
    Canvas(modifier.aspectRatio(1f)) {
        val cell = size.width / 8f
        for (rank in 0..7) {
            var file = 0
            for (token in rows.getOrElse(rank) { "8" }) {
                if (token.isDigit()) {
                    repeat(token.digitToInt()) { f -> drawRect(if ((rank + file + f) % 2 == 0) Color(0xFFE7E3D8) else Color(0xFF79927E), Offset((file + f) * cell, rank * cell), androidx.compose.ui.geometry.Size(cell, cell)) }
                    file += token.digitToInt()
                } else {
                    drawRect(if ((rank + file) % 2 == 0) Color(0xFFE7E3D8) else Color(0xFF79927E), Offset(file * cell, rank * cell), androidx.compose.ui.geometry.Size(cell, cell))
                    val glyph = pieceGlyph[token].orEmpty()
                    drawContext.canvas.nativeCanvas.drawText(glyph, (file + .5f) * cell, (rank + .76f) * cell, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER; textSize = cell * .72f; color = if (token.isUpperCase()) android.graphics.Color.WHITE else android.graphics.Color.rgb(25, 30, 34); setShadowLayer(2f, 1f, 1f, android.graphics.Color.DKGRAY) })
                    file++
                }
            }
        }
        arrows.forEach { arrow ->
            fun center(square: String): Offset { val file = square[0] - 'a'; val rank = 8 - square[1].digitToInt(); return Offset((file + .5f) * cell, (rank + .5f) * cell) }
            val a = center(arrow.from); val b = center(arrow.to)
            drawLine(arrow.color.copy(alpha = .82f), a, b, cell * .10f, cap = StrokeCap.Round)
            val angle = kotlin.math.atan2(b.y - a.y, b.x - a.x)
            val head = cell * .25f
            val left = Offset(b.x - head * kotlin.math.cos(angle - .55f), b.y - head * kotlin.math.sin(angle - .55f))
            val right = Offset(b.x - head * kotlin.math.cos(angle + .55f), b.y - head * kotlin.math.sin(angle + .55f))
            val path = Path().apply { moveTo(b.x, b.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close() }
            drawPath(path, arrow.color)
        }
    }
}
