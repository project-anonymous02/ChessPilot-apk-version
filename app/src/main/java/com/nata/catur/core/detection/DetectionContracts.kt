package com.nata.catur.core.detection

import android.graphics.Bitmap
import com.nata.catur.core.fen.FenValidation
import com.nata.catur.core.fen.FenValidator

data class Point2(val x: Float, val y: Float)
/** Normalized detector heuristic score; it is not a calibrated probability. */\ndata class BoardQuad(val topLeft: Point2, val topRight: Point2, val bottomRight: Point2, val bottomLeft: Point2, val heuristicScore: Float)
data class SquareRegion(val file: Int, val rank: Int, val corners: List<Point2>)
data class PieceObservation(val piece: Char?, val confidence: Float, val source: String)
data class BoardObservation(val pieces: Map<String, PieceObservation>, val whiteAtBottom: Boolean, val confidence: Float)
data class PositionMetadata(val sideToMove: Char, val castlingRights: String, val enPassant: String, val halfMoveClock: Int, val fullMoveNumber: Int)

fun interface BoardDetector { fun detect(bitmap: Bitmap): Result<BoardQuad> }
fun interface SquareDetector { fun split(quad: BoardQuad, whiteAtBottom: Boolean): List<SquareRegion> }
fun interface PieceDetector { fun classify(bitmap: Bitmap, square: SquareRegion): PieceObservation }
fun interface PieceColorDetector { fun normalize(piece: Char, confidence: Float): PieceObservation }
fun interface BoardOrientationDetector { fun resolve(quad: BoardQuad, observations: List<PieceObservation>): Boolean? }
fun interface PositionChangeDetector { fun changed(previousFen: String?, nextFen: String): Boolean }

/** Never invents side-to-move, castling, en-passant, or move counters from pixels. */
class FenGenerator(private val minimumConfidence: Float = 0.92f) {
    fun generate(observation: BoardObservation, metadata: PositionMetadata): FenValidation {
        if (observation.pieces.size != 64) return FenValidation.Invalid("Expected exactly 64 square observations")
        if (observation.pieces.values.any { it.piece == null || it.confidence < minimumConfidence }) return FenValidation.Invalid("Piece recognition confidence is below threshold; correct the board first")
        if (metadata.sideToMove !in setOf('w', 'b') || metadata.halfMoveClock < 0 || metadata.fullMoveNumber < 1) return FenValidation.Invalid("Position metadata is incomplete or invalid")
        val castling = metadata.castlingRights.ifBlank { "-" }
        val ep = metadata.enPassant.ifBlank { "-" }
        val ranks = (8 downTo 1).map { rank ->
            val row = StringBuilder(); var empty = 0
            for (file in 'a'..'h') {
                val piece = observation.pieces["$file$rank"]?.piece ?: return FenValidation.Invalid("Missing square $file$rank")
                if (piece == '.') empty++ else { if (empty > 0) { row.append(empty); empty = 0 }; row.append(piece) }
            }
            if (empty > 0) row.append(empty)
            row.toString()
        }
        val fen = ranks.joinToString("/") + " ${metadata.sideToMove} $castling $ep ${metadata.halfMoveClock} ${metadata.fullMoveNumber}"
        return FenValidator.validate(fen)
    }
}

object StandardSquareDetector : SquareDetector {
    override fun split(quad: BoardQuad, whiteAtBottom: Boolean): List<SquareRegion> {
        fun interpolate(a: Point2, b: Point2, t: Float) = Point2(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        return buildList(64) {
            for (row in 0..7) for (column in 0..7) {
                val x0 = column / 8f; val x1 = (column + 1) / 8f
                val y0 = row / 8f; val y1 = (row + 1) / 8f
                fun at(x: Float, y: Float): Point2 = interpolate(interpolate(quad.topLeft, quad.topRight, x), interpolate(quad.bottomLeft, quad.bottomRight, x), y)
                val file = if (whiteAtBottom) column else 7 - column
                val rank = if (whiteAtBottom) 8 - row else 1 + row
                add(SquareRegion(file, rank, listOf(at(x0,y0), at(x1,y0), at(x1,y1), at(x0,y1))))
            }
        }
    }
}
