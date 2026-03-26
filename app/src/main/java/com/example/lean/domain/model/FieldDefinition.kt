package com.example.lean.domain.model

import androidx.annotation.StringRes

enum class SuggestionType {
    FIO,
    ADDRESS,
    ORGANIZATION,
    EMAIL,
    PASSPORT_ISSUER,
    PASSPORT_DEPT_CODE,
    NONE
}

data class FieldDefinition(
    val id: FieldId,
    @StringRes val labelRes: Int,
    val required: Boolean,
    val inputType: Int,
    val suggestionType: SuggestionType = SuggestionType.NONE,
    val isCurrency: Boolean = false,
    val isDate: Boolean = false
)
