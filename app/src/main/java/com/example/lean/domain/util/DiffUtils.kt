package com.example.lean.domain.util

import com.example.lean.domain.model.ChangeType
import com.example.lean.domain.model.FieldChange
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.model.LoanApplication

object DiffUtils {
    // Computes per-field changes for history tracking.
    fun diff(oldApp: LoanApplication?, newApp: LoanApplication): List<FieldChange> {
        if (oldApp == null) {
            return buildInitialChanges(newApp)
        }
        val changes = mutableListOf<FieldChange>()
        val fieldIds = (oldApp.fieldValues.keys + newApp.fieldValues.keys +
            oldApp.moneyValues.keys + newApp.moneyValues.keys).toSet()

        fieldIds.forEach { fieldId ->
            val oldValue = valueFor(oldApp, fieldId)
            val newValue = valueFor(newApp, fieldId)
            if (oldValue == newValue) return@forEach
            val type = when {
                oldValue.isEmpty() && newValue.isNotEmpty() -> ChangeType.ADDED
                oldValue.isNotEmpty() && newValue.isEmpty() -> ChangeType.REMOVED
                else -> ChangeType.UPDATED
            }
            changes.add(FieldChange(fieldId, type, oldValue, newValue))
        }
        return changes
    }

    private fun buildInitialChanges(app: LoanApplication): List<FieldChange> {
        val changes = mutableListOf<FieldChange>()
        val fieldIds = (app.fieldValues.keys + app.moneyValues.keys).toSet()
        fieldIds.forEach { fieldId ->
            val value = valueFor(app, fieldId)
            if (value.isNotEmpty()) {
                changes.add(FieldChange(fieldId, ChangeType.ADDED, "", value))
            }
        }
        return changes
    }

    private fun valueFor(app: LoanApplication, fieldId: FieldId): String {
        val text = app.fieldValues[fieldId]
        if (!text.isNullOrBlank()) return text
        val money = app.moneyValues[fieldId]
        if (money != null) {
            return com.example.lean.domain.util.FormatUtils.formatMoney(money)
        }
        return ""
    }
}
