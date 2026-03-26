package com.example.lean.domain.util

import com.example.lean.domain.model.FieldId
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationTest {
    @Test
    fun requiredFieldFailsWhenBlank() {
        val result = Validation.validate(FieldId.FULL_NAME, "", true)
        assertFalse(result.isValid)
    }

    @Test
    fun emailValidation() {
        assertTrue(Validation.validate(FieldId.EMAIL, "user@example.com", true).isValid)
        assertFalse(Validation.validate(FieldId.EMAIL, "user.example.com", true).isValid)
    }

    @Test
    fun phoneValidation() {
        assertTrue(Validation.validate(FieldId.PHONE, "+7 (999) 111-22-33", true).isValid)
        assertFalse(Validation.validate(FieldId.PHONE, "123", true).isValid)
    }

    @Test
    fun innValidation() {
        assertTrue(Validation.validate(FieldId.INN, "1234567890", true).isValid)
        assertTrue(Validation.validate(FieldId.EMPLOYER_INN, "123456789012", true).isValid)
        assertFalse(Validation.validate(FieldId.INN, "123", true).isValid)
    }

    @Test
    fun snilsValidation() {
        assertTrue(Validation.validate(FieldId.SNILS, "123-456-789 01", true).isValid)
        assertFalse(Validation.validate(FieldId.SNILS, "123", true).isValid)
    }

    @Test
    fun passportAndPostalValidation() {
        assertTrue(Validation.validate(FieldId.PASSPORT_SERIES_NUMBER, "1234 567890", true).isValid)
        assertTrue(Validation.validate(FieldId.PASSPORT_DEPT_CODE, "123-456", true).isValid)
        assertFalse(Validation.validate(FieldId.PASSPORT_DEPT_CODE, "12-345", true).isValid)
        assertTrue(Validation.validate(FieldId.POSTAL_CODE, "123456", true).isValid)
        assertFalse(Validation.validate(FieldId.POSTAL_CODE, "123", true).isValid)
    }

    @Test
    fun termMonthsValidation() {
        assertTrue(Validation.validate(FieldId.TERM_MONTHS, "12", true).isValid)
        assertFalse(Validation.validate(FieldId.TERM_MONTHS, "0", true).isValid)
    }
}
