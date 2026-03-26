package com.example.lean.domain.config

import android.text.InputType
import com.example.lean.R
import com.example.lean.domain.model.FieldDefinition
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.model.LoanType
import com.example.lean.domain.model.SuggestionType

object FormConfig {
    private val commonPassport = listOf(
        FieldDefinition(FieldId.PASSPORT_SERIES_NUMBER, R.string.field_passport_series_number, true, InputType.TYPE_CLASS_NUMBER),
        FieldDefinition(
            FieldId.PASSPORT_ISSUER,
            R.string.field_passport_issuer,
            true,
            InputType.TYPE_CLASS_TEXT,
            suggestionType = SuggestionType.PASSPORT_ISSUER
        ),
        FieldDefinition(FieldId.PASSPORT_DATE, R.string.field_passport_date, true, InputType.TYPE_CLASS_DATETIME, isDate = true),
        FieldDefinition(
            FieldId.PASSPORT_DEPT_CODE,
            R.string.field_passport_dept_code,
            true,
            InputType.TYPE_CLASS_TEXT,
            suggestionType = SuggestionType.PASSPORT_DEPT_CODE
        )
    )

    private val commonContacts = listOf(
        FieldDefinition(FieldId.EMAIL, R.string.field_email, false, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, suggestionType = SuggestionType.EMAIL),
        FieldDefinition(FieldId.PHONE, R.string.field_phone, true, InputType.TYPE_CLASS_PHONE)
    )

    private val commonEmployment = listOf(
        FieldDefinition(FieldId.ORGANIZATION_NAME, R.string.field_org_name, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.ORGANIZATION),
        FieldDefinition(FieldId.EMPLOYER_INN, R.string.field_employer_inn, true, InputType.TYPE_CLASS_NUMBER)
    )

    private val commonIdentity = listOf(
        FieldDefinition(FieldId.INN, R.string.field_inn, true, InputType.TYPE_CLASS_NUMBER),
        FieldDefinition(FieldId.ADDRESS, R.string.field_address, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.ADDRESS),
        FieldDefinition(FieldId.SNILS, R.string.field_snils, true, InputType.TYPE_CLASS_NUMBER)
    )

    private val monthlyIncome = FieldDefinition(
        FieldId.MONTHLY_INCOME,
        R.string.field_monthly_income,
        true,
        InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL,
        isCurrency = true
    )

    private val desiredAmount = FieldDefinition(
        FieldId.DESIRED_AMOUNT,
        R.string.field_desired_amount,
        true,
        InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL,
        isCurrency = true
    )

    private val termMonths = FieldDefinition(
        FieldId.TERM_MONTHS,
        R.string.field_term_months,
        true,
        InputType.TYPE_CLASS_NUMBER
    )

    fun fieldsFor(type: LoanType): List<FieldDefinition> = when (type) {
        LoanType.CONSUMER -> listOf(
            FieldDefinition(FieldId.FULL_NAME, R.string.field_full_name, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.FIO),
            *commonPassport.toTypedArray(),
            *commonIdentity.toTypedArray(),
            *commonContacts.toTypedArray(),
            *commonEmployment.toTypedArray(),
            monthlyIncome,
            desiredAmount,
            termMonths
        )
        LoanType.CREDIT_CARD -> listOf(
            FieldDefinition(FieldId.FULL_NAME, R.string.field_full_name, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.FIO),
            *commonPassport.toTypedArray(),
            *commonIdentity.toTypedArray(),
            FieldDefinition(FieldId.POSTAL_CODE, R.string.field_postal_code, true, InputType.TYPE_CLASS_NUMBER),
            FieldDefinition(FieldId.PHONE, R.string.field_phone, true, InputType.TYPE_CLASS_PHONE),
            *commonEmployment.toTypedArray(),
            monthlyIncome
        )
        LoanType.MORTGAGE -> listOf(
            FieldDefinition(FieldId.FULL_NAME, R.string.field_full_name, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.FIO),
            *commonPassport.toTypedArray(),
            *commonIdentity.toTypedArray(),
            *commonContacts.toTypedArray(),
            *commonEmployment.toTypedArray(),
            monthlyIncome,
            FieldDefinition(FieldId.PURCHASE_ADDRESS, R.string.field_purchase_address, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.ADDRESS),
            desiredAmount,
            termMonths
        )
        LoanType.AUTO -> listOf(
            FieldDefinition(FieldId.LAST_NAME, R.string.field_last_name, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.FIO),
            FieldDefinition(FieldId.FIRST_NAME, R.string.field_first_name, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.FIO),
            FieldDefinition(FieldId.MIDDLE_NAME, R.string.field_middle_name, false, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.FIO),
            *commonPassport.toTypedArray(),
            *commonIdentity.toTypedArray(),
            *commonContacts.toTypedArray(),
            *commonEmployment.toTypedArray(),
            monthlyIncome,
            FieldDefinition(FieldId.CAR_BRAND, R.string.field_car_brand, true, InputType.TYPE_CLASS_TEXT),
            desiredAmount,
            termMonths
        )
        LoanType.LEASING -> listOf(
            FieldDefinition(FieldId.FULL_NAME, R.string.field_full_name, true, InputType.TYPE_CLASS_TEXT, suggestionType = SuggestionType.FIO),
            *commonPassport.toTypedArray(),
            *commonIdentity.toTypedArray(),
            *commonContacts.toTypedArray(),
            *commonEmployment.toTypedArray(),
            monthlyIncome,
            FieldDefinition(FieldId.LEASING_OBJECT, R.string.field_leasing_object, true, InputType.TYPE_CLASS_TEXT),
            desiredAmount,
            termMonths
        )
    }

    fun stepsFor(type: LoanType): List<List<FieldId>> {
        val all = fieldsFor(type).map { it.id }
        val stepSize = kotlin.math.max(4, all.size / 3)
        val steps = mutableListOf<List<FieldId>>()
        var index = 0
        while (index < all.size) {
            val next = kotlin.math.min(all.size, index + stepSize)
            steps.add(all.subList(index, next))
            index = next
        }
        return steps
    }

    fun definitionFor(type: LoanType, id: FieldId): FieldDefinition =
        fieldsFor(type).first { it.id == id }
}
