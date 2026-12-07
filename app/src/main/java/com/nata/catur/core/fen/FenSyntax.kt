package com.nata.catur.core.fen

object FenSyntax {
    private val piece = Regex("[prnbqkPRNBQK]")
    fun isSyntacticallyValid(fen: String): Boolean {
        val fields = fen.trim().split(Regex("\\s+"))
        if (fields.size != 6 || fields[1] !in setOf("w", "b")) return false
        val ranks = fields[0].split('/')
        if (ranks.size != 8) return false
        var whiteKings = 0; var blackKings = 0
        for (rank in ranks) {
            var files = 0
            var previousWasDigit = false
            for (c in rank) {
                if (c in '1'..'8') {
                    if (previousWasDigit) return false
                    files += c.digitToInt()
                    previousWasDigit = true
                } else if (piece.matches(c.toString())) {
                    files++
                    previousWasDigit = false
                    if (c == 'K') whiteKings++
                    if (c == 'k') blackKings++
                } else return false
                if (files > 8) return false
            }
            if (files != 8) return false
        }
        if (whiteKings != 1 || blackKings != 1) return false
        if (fields[2] != "-" && (fields[2].any { it !in "KQkq" } || fields[2].toSet().size != fields[2].length)) return false
        if (fields[3] != "-" && !Regex("[a-h][36]").matches(fields[3])) return false
        if (!fields[4].matches(Regex("0|[1-9][0-9]*")) || !fields[5].matches(Regex("[1-9][0-9]*"))) return false
        if (fields[4].toLongOrNull() == null || fields[5].toLongOrNull() == null) return false
        return true
    }

    /** Checks position-level invariants not guaranteed by a permissive FEN parser. */
    fun positionLegalityError(fen: String): String? {
        val fields = fen.trim().split(Regex("\\s+"))
        val board = Array(8) { CharArray(8) { '.' } }
        fields[0].split('/').forEachIndexed { row, rank ->
            var col = 0
            rank.forEach { token -> if (token in '1'..'8') col += token.digitToInt() else board[row][col++] = token }
        }
        fun locate(piece: Char): Pair<Int, Int> {
            for (r in 0..7) for (c in 0..7) if (board[r][c] == piece) return r to c
            return -1 to -1
        }
        val whiteKing = locate('K'); val blackKing = locate('k')
        if (kotlin.math.abs(whiteKing.first - blackKing.first) <= 1 && kotlin.math.abs(whiteKing.second - blackKing.second) <= 1) return "Kings cannot occupy adjacent squares"
        if ((0..7).any { board[0][it] == 'P' || board[0][it] == 'p' || board[7][it] == 'P' || board[7][it] == 'p' }) return "A pawn cannot occupy rank one or eight"
        val whitePieceCount = board.sumOf { row -> row.count { it.isUpperCase() } }
        val blackPieceCount = board.sumOf { row -> row.count { it.isLowerCase() } }
        val whitePawnCount = board.sumOf { row -> row.count { it == 'P' } }
        val blackPawnCount = board.sumOf { row -> row.count { it == 'p' } }
        if (whitePieceCount > 16 || blackPieceCount > 16) return "A side cannot have more than 16 pieces"
        if (whitePawnCount > 8 || blackPawnCount > 8) return "A side cannot have more than 8 pawns"
        fun inside(r: Int, c: Int) = r in 0..7 && c in 0..7
        fun attacked(targetRow: Int, targetCol: Int, byWhite: Boolean): Boolean {
            val pawnRow = targetRow + if (byWhite) 1 else -1
            val pawn = if (byWhite) 'P' else 'p'
            for (dc in intArrayOf(-1, 1)) { val c = targetCol + dc; if (inside(pawnRow, c) && board[pawnRow][c] == pawn) return true }
            val knight = if (byWhite) 'N' else 'n'
            val knightOffsets = arrayOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
            if (knightOffsets.any { (dr, dc) -> inside(targetRow + dr, targetCol + dc) && board[targetRow + dr][targetCol + dc] == knight }) return true
            val king = if (byWhite) 'K' else 'k'
            for (dr in -1..1) for (dc in -1..1) if ((dr != 0 || dc != 0) && inside(targetRow + dr, targetCol + dc) && board[targetRow + dr][targetCol + dc] == king) return true
            val directions = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1, -1 to -1, -1 to 1, 1 to -1, 1 to 1)
            directions.forEachIndexed { index, (dr, dc) ->
                var r = targetRow + dr; var c = targetCol + dc
                while (inside(r, c)) {
                    val found = board[r][c]
                    if (found != '.') {
                        val sameColor = if (byWhite) found.isUpperCase() else found.isLowerCase()
                        if (sameColor) {
                            val validSlider = found.equals('Q', true) || (index < 4 && found.equals('R', true)) || (index >= 4 && found.equals('B', true))
                            if (validSlider) return true
                        }
                        break
                    }
                    r += dr; c += dc
                }
            }
            return false
        }
        val whiteToMove = fields[1] == "w"
        val kingThatMustBeSafe = if (whiteToMove) blackKing else whiteKing
        if (attacked(kingThatMustBeSafe.first, kingThatMustBeSafe.second, byWhite = whiteToMove)) return "The side that just moved left its own king in check"
        if (fields[2] != "-") {
            for (right in fields[2]) {
                val kingSquare = if (right.isUpperCase()) 7 to 4 else 0 to 4
                val rookSquare = when (right) { 'K' -> 7 to 7; 'Q' -> 7 to 0; 'k' -> 0 to 7; else -> 0 to 0 }
                val expectedKing = if (right.isUpperCase()) 'K' else 'k'
                val expectedRook = if (right.isUpperCase()) 'R' else 'r'
                if (board[kingSquare.first][kingSquare.second] != expectedKing || board[rookSquare.first][rookSquare.second] != expectedRook) return "Castling right $right requires the original king and rook squares to be occupied"
            }
        }
        if (fields[3] != "-") {
            val file = fields[3][0] - 'a'; val targetRank = fields[3][1].digitToInt(); val expectedRank = if (whiteToMove) 6 else 3
            if (targetRank != expectedRank) return "En-passant target rank is inconsistent with the side to move"
            val targetRow = 8 - targetRank
            if (board[targetRow][file] != '.') return "En-passant target square must be empty"
            val pawnRow = if (whiteToMove) targetRow + 1 else targetRow - 1
            val originRow = if (whiteToMove) targetRow - 1 else targetRow + 1
            val movedPawn = if (whiteToMove) 'p' else 'P'
            if (!inside(pawnRow, file) || board[pawnRow][file] != movedPawn || !inside(originRow, file) || board[originRow][file] != '.') return "En-passant target does not match a just-completed two-square pawn move"
        }
        return null
    }
}
