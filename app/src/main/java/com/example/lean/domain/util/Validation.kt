package com.example.lean.domain.util

import com.example.lean.domain.model.FieldId

object Validation {
    data class Result(val isValid: Boolean, val error: String? = null)

    fun validate(fieldId: FieldId, value: String, required: Boolean): Result {
        if (required && value.isBlank()) {
            return Result(false, "Обязательное поле")
        }
        if (value.isBlank()) return Result(true)

        return when (fieldId) {
            FieldId.EMAIL -> if (value.contains("@")) Result(true) else Result(false, "Некорректный email")
            FieldId.PHONE -> if (digits(value).length in 10..15) Result(true) else Result(false, "Некорректный телефон")
            FieldId.INN, FieldId.EMPLOYER_INN -> {
                val len = digits(value).length
                if (len == 10 || len == 12) Result(true) else Result(false, "ИНН должен содержать 10 или 12 цифр")
            }
            FieldId.SNILS -> if (digits(value).length == 11) Result(true) else Result(false, "СНИЛС должен содержать 11 цифр")
            FieldId.PASSPORT_SERIES_NUMBER -> if (digits(value).length == 10) Result(true) else Result(false, "Серия и номер паспорта: 10 цифр")
            FieldId.PASSPORT_DEPT_CODE -> if (Regex("\\d{3}-\\d{3}").matches(value)) Result(true) else Result(false, "Код подразделения: 000-000")
            FieldId.POSTAL_CODE -> if (digits(value).length == 6) Result(true) else Result(false, "Почтовый индекс: 6 цифр")
            FieldId.TERM_MONTHS -> if (digits(value).toIntOrNull()?.let { it > 0 } == true) Result(true) else Result(false, "Срок должен быть больше 0")
            else -> Result(true)
        }
    }

    fun digits(value: String): String = value.filter { it.isDigit() }
}
