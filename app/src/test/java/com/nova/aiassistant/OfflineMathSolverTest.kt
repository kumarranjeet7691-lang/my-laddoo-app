package com.nova.aiassistant

import com.nova.aiassistant.ai.OfflineMathSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineMathSolverTest {
    @Test
    fun solvesBasicArithmeticOffline() {
        assertEquals("Jawab hai: **4**", OfflineMathSolver.solve("2+2"))
        assertEquals("Jawab hai: **7**", OfflineMathSolver.solve(" 10 - 3 "))
        assertEquals("Jawab hai: **12**", OfflineMathSolver.solve("3 x 4"))
        assertEquals("Jawab hai: **2.5**", OfflineMathSolver.solve("5 / 2"))
    }

    @Test
    fun divisionByZeroReturnsHelpfulMessage() {
        assertEquals("Zero se divide nahi kar sakte!", OfflineMathSolver.solve("10 / 0"))
    }

    @Test
    fun unsupportedExpressionsAreRejected() {
        assertNull(OfflineMathSolver.solve("2+2+2"))
        assertNull(OfflineMathSolver.solve("open settings"))
        assertNull(OfflineMathSolver.solve(""))
    }
}
