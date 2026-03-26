package com.example.lean.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanCalculatorTest {
    @Test
    fun monthlyPayment_isPositive() {
        val payment = LoanCalculator.monthlyPayment(100000.0, 12, 0.10)
        assertTrue(payment > 0)
    }

    @Test
    fun probabilityRatio_handlesZeroIncome() {
        val ratio = LoanCalculator.probabilityRatio(0.0, 1000.0)
        assertEquals(Double.MAX_VALUE, ratio, 0.0)
    }
}
