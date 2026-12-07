package com.nata.catur.core.detection

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Fast axis-aligned detector for 2-D board screenshots. Perspective camera boards need a separate quad model. */
class CheckerboardBoardDetector(private val maxDimension: Int = 320) : BoardDetector {
    override fun detect(bitmap: Bitmap): Result<BoardQuad> = runCatching {
        require(bitmap.width >= 128 && bitmap.height >= 128) { "Image is too small for board detection" }
        val scale = min(1f, maxDimension.toFloat() / max(bitmap.width, bitmap.height))
        val w = max(1, (bitmap.width * scale).toInt())
        val h = max(1, (bitmap.height * scale).toInt())
        val reduced = if (w == bitmap.width && h == bitmap.height) bitmap else Bitmap.createScaledBitmap(bitmap, w, h, true)
        val pixels = IntArray(w * h)
        reduced.getPixels(pixels, 0, w, 0, 0, w, h)
        if (reduced !== bitmap) reduced.recycle()
        val gray = IntArray(pixels.size) { i ->
            val c = pixels[i]; (0.299 * ((c shr 16) and 255) + 0.587 * ((c shr 8) and 255) + 0.114 * (c and 255)).toInt()
        }
        val integral = LongArray((w + 1) * (h + 1))
        for (y in 1..h) {
            var rowSum = 0L
            for (x in 1..w) { rowSum += gray[(y - 1) * w + x - 1]; integral[y * (w + 1) + x] = integral[(y - 1) * (w + 1) + x] + rowSum }
        }
        fun mean(x: Int, y: Int, side: Int): Double {
            val x2 = x + side; val y2 = y + side; val stride = w + 1
            val sum = integral[y2 * stride + x2] - integral[y * stride + x2] - integral[y2 * stride + x] + integral[y * stride + x]
            return sum.toDouble() / (side * side)
        }
        data class Hit(val x: Int, val y: Int, val side: Int, val score: Double, val contrast: Double)
        var best: Hit? = null
        val minSide = (min(w, h) * 0.42f).toInt()
        val maxSide = (min(w, h) * 0.98f).toInt()
        for (boardSide in minSide..maxSide step 5) {
            val cell = boardSide / 8
            if (cell < 10) continue
            val patch = max(2, cell / 9)
            val offset = cell / 4
            val stride = max(2, cell / 3)
            val posStep = max(2, cell / 2)
            for (top in 0..(h - boardSide) step posStep) for (left in 0..(w - boardSide) step posStep) {
                var lightSum = 0.0; var darkSum = 0.0; var lightSq = 0.0; var darkSq = 0.0; var lc = 0; var dc = 0
                for (r in 0..7) for (f in 0..7) {
                    val sx = left + f * cell; val sy = top + r * cell
                    val v = (mean(sx + offset, sy + offset, patch) + mean(sx + cell - offset - patch, sy + offset, patch) + mean(sx + offset, sy + cell - offset - patch, patch) + mean(sx + cell - offset - patch, sy + cell - offset - patch, patch)) / 4.0
                    if ((r + f) % 2 == 0) { lightSum += v; lightSq += v * v; lc++ } else { darkSum += v; darkSq += v * v; dc++ }
                }
                val lm = lightSum / lc; val dm = darkSum / dc
                val variance = max(0.0, lightSq / lc - lm * lm) + max(0.0, darkSq / dc - dm * dm)
                val contrast = abs(lm - dm)
                val score = contrast / (sqrt(variance) + 5.0)
                if (contrast >= 9.0 && (best == null || score > best!!.score)) best = Hit(left, top, cell * 8, score, contrast)
            }
        }
        val hit = best ?: error("No convincing 8x8 checkerboard found")
        require(hit.score >= 0.65) { "Checkerboard heuristic score too low (${hit.score})" }
        val inv = 1f / scale
        BoardQuad(Point2(hit.x * inv, hit.y * inv), Point2((hit.x + hit.side) * inv, hit.y * inv), Point2((hit.x + hit.side) * inv, (hit.y + hit.side) * inv), Point2(hit.x * inv, (hit.y + hit.side) * inv), (hit.score / 4.0).toFloat().coerceIn(0f, 1f))
    }
}
