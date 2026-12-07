package com.nata.catur

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nata.catur.core.analysis.EngineCandidate
import com.nata.catur.core.detection.CheckerboardBoardDetector
import com.nata.catur.core.fen.FenValidation
import com.nata.catur.core.fen.FenValidator
import com.nata.catur.core.engine.UciEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


private fun decodeSampledBitmap(context: Context, uri: Uri, maxDimension: Int = 1280): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = context.contentResolver.openInputStream(uri)
        ?: error("Gambar tidak dapat dibuka")
    boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Format gambar tidak valid" }

    var sampleSize = 1
    val largestSide = maxOf(bounds.outWidth, bounds.outHeight).toLong()
    while (largestSide / sampleSize > maxDimension) sampleSize *= 2

    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    val imageStream = context.contentResolver.openInputStream(uri)
        ?: error("Gambar tidak dapat dibuka ulang")
    return imageStream.use { BitmapFactory.decodeStream(it, null, options) }
        ?: error("Gambar gagal didekode")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { CaturScreen() } }
}

private data class Arrow(val from: String, val to: String, val label: String, val color: Color)

@Composable
private fun CaturScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { UciEngine(context) }
    val labels = listOf("100%", "86%", "67%", "45%")
    val colors = listOf(Color(0xFF39D98A), Color(0xFF55A8FF), Color(0xFFFFC857), Color(0xFFFF7B72))
    var selected by remember { mutableIntStateOf(0) }
    var fen by remember { mutableStateOf("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1") }
    var candidates by remember { mutableStateOf<List<EngineCandidate>>(emptyList()) }
    var status by remember { mutableStateOf("Stockfish 19 Lite Single WASM siap dimuat secara lokal.") }
    var busy by remember { mutableStateOf(false) }
    var showEngineLicense by remember { mutableStateOf(false) }
    var engineLicenseText by remember { mutableStateOf("Memuat teks lisensi...") }
    val rows = remember(fen) { if (fen.length <= 256) fen.substringBefore(' ').split('/').take(8) else emptyList() }
    val arrows = candidates.filter { it.isLegal }.map { candidate -> Arrow(candidate.from, candidate.to, "${candidate.categoryPercent}%", colors.getOrElse(candidate.rank - 1) { Color.White }) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = "Mendeteksi geometri papan dari gambar pilihan..."
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = decodeSampledBitmap(context, uri)
                    try {
                        CheckerboardBoardDetector().detect(bitmap).getOrThrow()
                    } finally {
                        if (!bitmap.isRecycled) bitmap.recycle()
                    }
                }
            }
            status = result.fold({ "Papan terdeteksi · skor heuristik ${(it.heuristicScore * 100).toInt()}/100 (bukan probabilitas) · ${it.topLeft.x.toInt()},${it.topLeft.y.toInt()} → ${it.bottomRight.x.toInt()},${it.bottomRight.y.toInt()}. Pengenalan bidak memerlukan classifier tervalidasi." }, { "Board detector: ${it.message}" })
            busy = false
        }
    }
    LaunchedEffect(showEngineLicense) {
        if (showEngineLicense) {
            engineLicenseText = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open("engine/Copying.txt").bufferedReader().use { it.readText() }
                }.getOrElse { "Teks GPL-3.0 tidak ditemukan di APK. Source resmi: https://github.com/nmrugg/stockfish.js/tree/v19.0.1" }
            }
        }
    }
    DisposableEffect(engine) {
        onDispose { CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { runCatching { engine.close() } } }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF10151D)) {
            Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AndroidView(factory = { engine.webView }, modifier = Modifier.size(1.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("CATUR", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("LOCAL CHESS ANALYSIS · NATA", color = Color(0xFF9BA8B8), fontSize = 10.sp)
                    }
                    Surface(color = Color(0xFF1E2937), shape = RoundedCornerShape(20.dp)) {
                        Text(if (busy) "WORKING" else "WASM · OFFLINE", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Color(0xFFB6C3D2), fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    labels.forEachIndexed { index, label ->
                        Surface(onClick = { selected = index }, modifier = Modifier.weight(1f), color = if (selected == index) Color(0xFF315C50) else Color(0xFF202A36), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("PV ${index + 1}", color = Color(0xFFAAB7C5), fontSize = 9.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                ChessBoard(rows, arrows, Modifier.fillMaxWidth())
                if (candidates.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    candidates.forEach { candidate ->
                        val color = colors.getOrElse(candidate.rank - 1) { Color.White }
                        Text("${candidate.categoryPercent}%  ${candidate.san}  ·  ${candidate.uci}  ·  ${candidate.evaluation}  ·  depth ${candidate.depth}", modifier = Modifier.testTag("catur_candidate"), color = color, fontSize = 11.sp, fontWeight = if (selected == candidate.rank - 1) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(color = Color(0xFF1B2430), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("SYSTEM STATUS", color = Color(0xFF9BA8B8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(status, modifier = Modifier.testTag("catur_status"), color = Color.White, fontSize = 12.sp)
                        TextButton(onClick = { showEngineLicense = true }, contentPadding = PaddingValues(0.dp)) {
                            Text("STOCKFISH.JS 19.0.1 · GPL-3.0 LICENSE", fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = fen, onValueChange = { value ->
                    if (!busy && value != fen) {
                        fen = value
                        candidates = emptyList()
                        selected = 0
                        status = "FEN berubah. Jalankan analisis ulang untuk posisi terbaru."
                    }
                }, modifier = Modifier.fillMaxWidth().testTag("catur_fen"), enabled = !busy, label = { Text("FEN position") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (busy) return@Button
                        val requestedFen = fen
                        candidates = emptyList()
                        selected = 0
                        busy = true
                        scope.launch {
                            try {
                                val validation = FenValidator.validate(requestedFen)
                                status = when (validation) {
                                    is FenValidation.Invalid -> "FEN ditolak: ${validation.reason}"
                                    is FenValidation.Valid -> "FEN valid. Menyiapkan Stockfish WASM lokal..."
                                }
                                if (validation is FenValidation.Valid) {
                                    engine.start()
                                    candidates = engine.analyse(validation.canonicalFen)
                                    status = if (candidates.isEmpty()) "Engine tidak menemukan kandidat legal." else "Analisis selesai · ${candidates.size} kandidat legal · tidak ada gerakan otomatis."
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (e: Exception) {
                                candidates = emptyList()
                                status = "Engine belum siap: ${e.message}"
                            } finally {
                                busy = false
                            }
                        }
                    }, modifier = Modifier.weight(1f).testTag("catur_analyze"), enabled = !busy) { Text(if (busy) "PROCESSING" else "ANALYZE") }
                    OutlinedButton(onClick = { imagePicker.launch("image/*") }, enabled = !busy) { Text("IMPORT IMAGE") }
                    OutlinedButton(onClick = { fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"; candidates = emptyList(); selected = 0; status = "Posisi awal dipulihkan. Siap dianalisis." }, enabled = !busy) { Text("RESET") }
                }
                Spacer(Modifier.height(8.dp))
                Text("Four labels map to MultiPV ranks 1–4, not win probabilities. Arrows are passive and never move pieces. No continuous screen capture or opponent-move tracking.", color = Color(0xFF8291A2), fontSize = 10.sp)
            }
        }
        if (showEngineLicense) {
            AlertDialog(
                onDismissRequest = { showEngineLicense = false },
                title = { Text("Stockfish.js · GPL-3.0") },
                text = {
                    Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                        Text("Stockfish.js 19.0.1 lite single-thread WASM is distributed as a separate, unmodified engine and communicates through UCI. It is provided without warranty. The complete license follows.\n\n", fontSize = 12.sp)
                        Text(engineLicenseText, fontSize = 10.sp)
                    }
                },
                confirmButton = { TextButton(onClick = { showEngineLicense = false }) { Text("CLOSE") } }
            )
        }
    }
}

@Composable
private fun ChessBoard(rows: List<String>, arrows: List<Arrow>, modifier: Modifier = Modifier) {
    val glyph = mapOf('K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙", 'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟")
    Canvas(modifier.aspectRatio(1f)) {
        val cell = size.width / 8f
        for (rank in 0..7) {
            var file = 0
            for (token in rows.getOrElse(rank) { "8" }) {
                if (token.isDigit()) {
                    repeat(token.digitToInt()) { step -> drawRect(if ((rank + file + step) % 2 == 0) Color(0xFFE7E3D8) else Color(0xFF79927E), Offset((file + step) * cell, rank * cell), androidx.compose.ui.geometry.Size(cell, cell)) }
                    file += token.digitToInt()
                } else {
                    drawRect(if ((rank + file) % 2 == 0) Color(0xFFE7E3D8) else Color(0xFF79927E), Offset(file * cell, rank * cell), androidx.compose.ui.geometry.Size(cell, cell))
                    drawContext.canvas.nativeCanvas.drawText(glyph[token].orEmpty(), (file + .5f) * cell, (rank + .76f) * cell, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER; textSize = cell * .72f; color = if (token.isUpperCase()) android.graphics.Color.WHITE else android.graphics.Color.rgb(25,30,34); setShadowLayer(2f,1f,1f,android.graphics.Color.DKGRAY) })
                    file++
                }
            }
        }
        arrows.forEach { arrow ->
            fun center(square: String): Offset { val file = square[0] - 'a'; val rank = 8 - square[1].digitToInt(); return Offset((file + .5f) * cell, (rank + .5f) * cell) }
            val from = center(arrow.from); val to = center(arrow.to)
            drawLine(arrow.color.copy(alpha = .82f), from, to, cell * .10f, cap = StrokeCap.Round)
            val angle = kotlin.math.atan2(to.y - from.y, to.x - from.x); val head = cell * .25f
            val left = Offset(to.x - head * kotlin.math.cos(angle - .55f), to.y - head * kotlin.math.sin(angle - .55f))
            val right = Offset(to.x - head * kotlin.math.cos(angle + .55f), to.y - head * kotlin.math.sin(angle + .55f))
            val path = Path().apply { moveTo(to.x,to.y); lineTo(left.x,left.y); lineTo(right.x,right.y); close() }
            drawPath(path, arrow.color)
            drawContext.canvas.nativeCanvas.drawText(arrow.label, to.x + cell * .12f, to.y - cell * .12f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = cell * .18f; color = arrow.color.toArgb(); isFakeBoldText = true })
        }
    }
}
