package com.example.lean.domain.model

data class FieldChange(
    val fieldId: FieldId,
    val type: ChangeType,
    val oldValue: String,
    val newValue: String
)
