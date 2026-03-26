package com.example.lean.domain.model

data class DraftApplication(
    val application: LoanApplication,
    val stepIndex: Int
)
