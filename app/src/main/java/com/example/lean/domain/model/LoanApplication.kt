package com.example.lean.domain.model

import java.util.UUID


data class LoanApplication(
    val id: String = UUID.randomUUID().toString(),
    val type: LoanType,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val fieldValues: Map<FieldId, String> = emptyMap(),
    val moneyValues: Map<FieldId, MoneyValue> = emptyMap()
)
