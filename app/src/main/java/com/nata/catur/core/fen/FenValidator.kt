package com.nata.catur.core.fen

sealed interface FenValidation {
    data class Valid(val canonicalFen: String) : FenValidation
    data class Invalid(val reason: String) : FenValidation
}

object FenValidator {
    fun validate(fen: String): FenValidation {
        val fields = fen.trim().split(Regex("\\s+"))
        if (!FenSyntax.isSyntacticallyValid(fen)) {
            return FenValidation.Invalid("FEN syntax or board invariants are invalid")
        }
        FenSyntax.positionLegalityError(fen.trim())?.let { return FenValidation.Invalid(it) }
        // Normalize spacing and castling-right order without imposing parser-specific
        // restrictions on valid positions such as a side-to-move king in check.
        val castling = if (fields[2] == "-") "-" else "KQkq".filter { it in fields[2] }
        val canonical = listOf(fields[0], fields[1], castling, fields[3], fields[4], fields[5]).joinToString(" ")
        return FenValidation.Valid(canonical)
    }
}
