package com.example.lean.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanCalculatorTest {
    @Test
    fun monthlyPayment_returnsZero_forInvalidInput() {
        assertEquals(0.0, LoanCalculator.monthlyPayment(0.0, 12), 0.0001)
        assertEquals(0.0, LoanCalculator.monthlyPayment(1000.0, 0), 0.0001)
    }

    @Test
    fun monthlyPayment_calculatesExpectedValue() {
        val amount = 100_000.0
        val term = 12
        val rate = 0.10
        val monthlyRate = rate / 12.0
        val expected = (monthlyRate * amount) / (1 - Math.pow(1 + monthlyRate, -term.toDouble()))

        val actual = LoanCalculator.monthlyPayment(amount, term, rate)
        assertEquals(expected, actual, 0.0001)
        assertTrue(actual > 0)
    }

    @Test
    fun probabilityRatio_isPercentageOfIncome() {
        assertEquals(50.0, LoanCalculator.probabilityRatio(100_000.0, 50_000.0), 0.0001)
    }

    @Test
    fun probabilityRatio_handlesZeroIncome() {
        assertEquals(Double.MAX_VALUE, LoanCalculator.probabilityRatio(0.0, 10_000.0), 0.0)
    }
}
