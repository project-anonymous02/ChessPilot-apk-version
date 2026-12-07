package com.nata.catur.core.detection

import java.security.MessageDigest

object PositionChange : PositionChangeDetector {
    override fun changed(previousFen: String?, nextFen: String): Boolean = previousFen == null || digest(previousFen) != digest(nextFen)
    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
}
