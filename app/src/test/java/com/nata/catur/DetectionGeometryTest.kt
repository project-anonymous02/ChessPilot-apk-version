package com.nata.catur

import com.nata.catur.core.detection.BoardQuad
import com.nata.catur.core.detection.Point2
import com.nata.catur.core.detection.StandardSquareDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class DetectionGeometryTest {
    private val quad = BoardQuad(Point2(0f,0f), Point2(800f,0f), Point2(800f,800f), Point2(0f,800f), 1f)
    @Test fun mapsWhiteBottomOrientationToA8AtTopLeft() {
        val squares = StandardSquareDetector.split(quad, true)
        assertEquals(64, squares.size)
        assertEquals(0, squares.first().file)
        assertEquals(8, squares.first().rank)
        assertEquals(7, squares.last().file)
        assertEquals(1, squares.last().rank)
    }
    @Test fun mapsBlackBottomOrientationWithRotation() {
        val squares = StandardSquareDetector.split(quad, false)
        assertEquals(7, squares.first().file)
        assertEquals(1, squares.first().rank)
        assertEquals(0, squares.last().file)
        assertEquals(8, squares.last().rank)
    }
}
