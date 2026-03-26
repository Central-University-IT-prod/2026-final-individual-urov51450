package com.example.lean.domain.model

data class MoneyValue(
    val amount: Double,
    val currency: Currency
) {
    fun amountRoundedDown(): Long = kotlin.math.floor(amount).toLong()
    fun amountRoundedUp(): Long = kotlin.math.ceil(amount).toLong()
}
