package com.nova.aiassistant.ai

import java.util.Locale

/**
 * Small offline calculator for simple two-operand arithmetic expressions.
 * It intentionally rejects anything outside the supported grammar instead
 * of evaluating arbitrary user-provided code or expressions.
 */
object OfflineMathSolver {
    private val expression = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([+\-*/x])\s*(-?\d+(?:\.\d+)?)\s*$""")

    fun solve(input: String): String? {
        val match = expression.matchEntire(input) ?: return null
        val left = match.groupValues[1].toDoubleOrNull() ?: return null
        val operator = match.groupValues[2]
        val right = match.groupValues[3].toDoubleOrNull() ?: return null

        val result = when (operator) {
            "+" -> left + right
            "-" -> left - right
            "*", "x" -> left * right
            "/" -> {
                if (right == 0.0) return "Zero se divide nahi kar sakte!"
                left / right
            }
            else -> return null
        }

        if (!result.isFinite()) return "Is calculation ka finite result nahi hai."
        val formatted = if (result % 1.0 == 0.0 && result >= Long.MIN_VALUE && result <= Long.MAX_VALUE) {
            result.toLong().toString()
        } else {
            String.format(Locale.ROOT, "%.6f", result).trimEnd('0').trimEnd('.')
        }
        return "Jawab hai: **$formatted**"
    }
}
