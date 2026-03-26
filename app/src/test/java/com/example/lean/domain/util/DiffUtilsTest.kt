package com.example.lean.domain.util

import com.example.lean.domain.model.ChangeType
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.model.LoanApplication
import com.example.lean.domain.model.LoanType
import com.example.lean.domain.model.MoneyValue
import com.example.lean.domain.model.Currency
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

class DiffUtilsTest {
    private var previousLocale: Locale? = null

    @Before
    fun setUp() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        previousLocale?.let { Locale.setDefault(it) }
    }

    @Test
    fun diff_buildsInitialChanges() {
        val app = LoanApplication(
            type = LoanType.CONSUMER,
            fieldValues = mapOf(FieldId.FULL_NAME to "Иванов Иван"),
            moneyValues = mapOf(FieldId.MONTHLY_INCOME to MoneyValue(50000.0, Currency.RUB))
        )
        val changes = DiffUtils.diff(null, app)
        assertTrue(changes.any { it.fieldId == FieldId.FULL_NAME && it.type == ChangeType.ADDED })
        assertTrue(changes.any { it.fieldId == FieldId.MONTHLY_INCOME && it.type == ChangeType.ADDED })
    }

    @Test
    fun diff_detectsUpdatesAndRemovals() {
        val oldApp = LoanApplication(
            type = LoanType.CONSUMER,
            fieldValues = mapOf(FieldId.EMAIL to "old@example.com", FieldId.PHONE to "123"),
            moneyValues = mapOf(FieldId.MONTHLY_INCOME to MoneyValue(10000.0, Currency.RUB))
        )
        val newApp = LoanApplication(
            id = oldApp.id,
            type = LoanType.CONSUMER,
            fieldValues = mapOf(FieldId.EMAIL to "new@example.com"),
            moneyValues = mapOf(FieldId.MONTHLY_INCOME to MoneyValue(20000.0, Currency.RUB))
        )

        val changes = DiffUtils.diff(oldApp, newApp)
        assertTrue(changes.any { it.fieldId == FieldId.EMAIL && it.type == ChangeType.UPDATED })
        assertTrue(changes.any { it.fieldId == FieldId.PHONE && it.type == ChangeType.REMOVED })
        assertTrue(changes.any { it.fieldId == FieldId.MONTHLY_INCOME && it.type == ChangeType.UPDATED })
    }

    @Test
    fun diff_handlesNoChanges() {
        val app = LoanApplication(
            type = LoanType.CONSUMER,
            fieldValues = mapOf(FieldId.FULL_NAME to "Иванов Иван")
        )
        val changes = DiffUtils.diff(app, app)
        assertEquals(0, changes.size)
    }
}
