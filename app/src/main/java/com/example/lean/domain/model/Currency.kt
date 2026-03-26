package com.example.lean.domain.model

enum class Currency(val code: String) {
    RUB("RUB"),
    USD("USD"),
    EUR("EUR"),
    CNY("CNY"),
    USDT("USDT");

    companion object {
        fun fromCode(code: String): Currency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RUB
    }
}
