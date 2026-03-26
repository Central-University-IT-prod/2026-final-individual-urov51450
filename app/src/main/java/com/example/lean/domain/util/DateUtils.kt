package com.example.lean.domain.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    private val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

    fun format(date: Date): String = formatter.format(date)

    fun parse(value: String): Date? = runCatching { formatter.parse(value) }.getOrNull()
}
