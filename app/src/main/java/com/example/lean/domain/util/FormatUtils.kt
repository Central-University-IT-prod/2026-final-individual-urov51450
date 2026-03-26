package com.example.lean.domain.util

import com.example.lean.domain.model.Currency
import com.example.lean.domain.model.MoneyValue
import java.text.NumberFormat
import java.util.Locale

object FormatUtils {
    private val numberFormat = NumberFormat.getNumberInstance(Locale.getDefault())

    fun formatMoney(money: MoneyValue): String =
        "${numberFormat.format(money.amount)} ${money.currency.code}"

    fun formatRubles(value: Long): String =
        "${numberFormat.format(value)} ${Currency.RUB.code}"
}
