package com.example.lean.domain.util

import kotlin.math.pow

object LoanCalculator {
    fun monthlyPayment(amount: Double, termMonths: Int, annualRate: Double = 0.10): Double {
        if (amount <= 0 || termMonths <= 0) return 0.0
        val monthlyRate = annualRate / 12.0
        return (monthlyRate * amount) / (1 - (1 + monthlyRate).pow(-termMonths))
    }

    fun probabilityRatio(income: Double, payment: Double): Double {
        if (income <= 0) return Double.MAX_VALUE
        return payment / income * 100.0
    }
}
