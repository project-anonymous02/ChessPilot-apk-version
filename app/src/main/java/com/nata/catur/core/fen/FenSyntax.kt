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
            for (c in rank) {
                if (c in '1'..'8') files += c.digitToInt()
                else if (piece.matches(c.toString())) { files++; if (c == 'K') whiteKings++; if (c == 'k') blackKings++ }
                else return false
                if (files > 8) return false
            }
            if (files != 8) return false
        }
        if (whiteKings != 1 || blackKings != 1) return false
        if (fields[2] != "-" && (fields[2].any { it !in "KQkq" } || fields[2].toSet().size != fields[2].length)) return false
        if (fields[3] != "-" && !Regex("[a-h][36]").matches(fields[3])) return false
        if (fields[4].toIntOrNull()?.let { it < 0 } != false || fields[5].toIntOrNull()?.let { it < 1 } != false) return false
        return true
    }
}
