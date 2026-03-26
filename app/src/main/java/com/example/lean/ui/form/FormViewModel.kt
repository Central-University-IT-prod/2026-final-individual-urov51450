package com.example.lean.ui.form

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.config.FormConfig
import com.example.lean.domain.model.LoanApplication
import com.example.lean.domain.model.LoanType
import com.example.lean.domain.model.MoneyValue

class FormViewModel : ViewModel() {
    private val _stepIndex = MutableLiveData(0)
    val stepIndex: LiveData<Int> = _stepIndex

    var loanType: LoanType = LoanType.CONSUMER
        private set
    var createdAt: Long? = null
    var draftId: String? = null

    val fieldValues: MutableMap<FieldId, String> = mutableMapOf()
    val moneyValues: MutableMap<FieldId, MoneyValue> = mutableMapOf()

    fun setType(type: LoanType) {
        loanType = type
    }

    fun setStep(index: Int) {
        _stepIndex.value = index
    }

    fun steps(): List<List<FieldId>> = FormConfig.stepsFor(loanType)

    fun fieldsForStep(index: Int): List<FieldId> = steps().getOrNull(index) ?: emptyList()

    fun setValue(fieldId: FieldId, value: String) {
        fieldValues[fieldId] = value
    }

    fun setMoney(fieldId: FieldId, value: MoneyValue) {
        moneyValues[fieldId] = value
    }

    fun loadFrom(application: LoanApplication) {
        loanType = application.type
        createdAt = application.createdAt
        draftId = application.id
        fieldValues.clear()
        fieldValues.putAll(application.fieldValues)
        moneyValues.clear()
        moneyValues.putAll(application.moneyValues)
    }
}
