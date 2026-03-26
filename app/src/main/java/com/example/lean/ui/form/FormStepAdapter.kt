package com.example.lean.ui.form

import android.app.DatePickerDialog
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.domain.model.Currency
import com.example.lean.domain.model.FieldDefinition
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.model.LoanType
import com.example.lean.domain.model.MoneyValue
import com.example.lean.domain.model.SuggestionType
import com.example.lean.data.remote.SuggestionItem
import com.example.lean.data.remote.SuggestionsClient
import com.example.lean.domain.util.DateUtils
import com.example.lean.domain.util.Validation
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Calendar

class FormStepAdapter(
    private val loanType: LoanType,
    private val fields: List<FieldId>,
    private val viewModel: FormViewModel
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val suggestionsClient = SuggestionsClient()

    override fun getItemViewType(position: Int): Int {
        val def = definition(position)
        return if (def.isCurrency) 1 else 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 1) {
            val view = inflater.inflate(R.layout.item_field_currency, parent, false)
            CurrencyViewHolder(view)
        } else {
            val view = inflater.inflate(R.layout.item_field_text, parent, false)
            TextViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val def = definition(position)
        if (holder is TextViewHolder) {
            holder.bind(def)
        } else if (holder is CurrencyViewHolder) {
            holder.bind(def)
        }
    }

    override fun getItemCount(): Int = fields.size

    private fun definition(position: Int): FieldDefinition =
        com.example.lean.domain.config.FormConfig.definitionFor(loanType, fields[position])

    inner class TextViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val inputLayout: TextInputLayout = itemView.findViewById(R.id.input_layout)
        private val inputField: MaterialAutoCompleteTextView = itemView.findViewById(R.id.input_field)
        private var textWatcher: TextWatcher? = null
        private var suggestRunnable: Runnable? = null
        private var formatting: Boolean = false
        private var addressSuggestions: Map<String, SuggestionItem> = emptyMap()

        fun bind(def: FieldDefinition) {
            inputLayout.hint = itemView.context.getString(def.labelRes)
            inputField.inputType = def.inputType
            inputField.setText(viewModel.fieldValues[def.id].orEmpty())
            inputField.threshold = 1

            textWatcher?.let { inputField.removeTextChangedListener(it) }
            suggestRunnable?.let { inputField.removeCallbacks(it) }
            textWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    if (formatting) return
                    val value = s?.toString().orEmpty()
                    val formatted = formatIfNeeded(def.id, value)
                    if (formatted != value) {
                        formatting = true
                        inputField.setText(formatted)
                        inputField.setSelection(formatted.length)
                        formatting = false
                        return
                    }
                    viewModel.setValue(def.id, value)
                    val result = Validation.validate(def.id, value, def.required)
                    inputLayout.error = result.error
                    if (def.suggestionType != SuggestionType.NONE) {
                        // Дебаунс подсказок: не дергаем сеть на каждую клавишу.
                        suggestRunnable?.let { inputField.removeCallbacks(it) }
                        suggestRunnable = Runnable {
                            val currentText = inputField.text?.toString().orEmpty()
                            if (currentText != value) return@Runnable
                            suggestionsClient.fetchSuggestions(def.suggestionType, currentText) { list ->
                                if (inputField.text?.toString().orEmpty() != currentText) return@fetchSuggestions
                                addressSuggestions = if (def.suggestionType == SuggestionType.ADDRESS) {
                                    list.associateBy { it.value }
                                } else {
                                    emptyMap()
                                }
                                val adapter = ArrayAdapter(
                                    itemView.context,
                                    android.R.layout.simple_dropdown_item_1line,
                                    list.map { it.value }
                                )
                                inputField.setAdapter(adapter)
                                if (list.isNotEmpty() && inputField.hasFocus()) {
                                    inputField.showDropDown()
                                }
                            }
                        }
                        inputField.postDelayed(suggestRunnable, 300)
                    }
                }
            }
            inputField.addTextChangedListener(textWatcher)
            inputField.setOnItemClickListener { _, _, position, _ ->
                if (def.suggestionType == SuggestionType.ADDRESS) {
                    val selected = inputField.adapter?.getItem(position)?.toString().orEmpty()
                    val postal = addressSuggestions[selected]?.postalCode
                    // Индекс заполняем автоматически из подсказки адреса.
                    if (!postal.isNullOrBlank()) {
                        viewModel.setValue(FieldId.POSTAL_CODE, postal)
                    }
                }
            }

            if (def.isDate) {
                inputField.isFocusable = false
                inputField.isClickable = true
                inputField.setOnClickListener {
                    val now = Calendar.getInstance()
                    val dialog = DatePickerDialog(
                        itemView.context,
                        { _, year, month, day ->
                            val cal = Calendar.getInstance()
                            cal.set(year, month, day)
                            val formatted = DateUtils.format(cal.time)
                            inputField.setText(formatted)
                        },
                        now.get(Calendar.YEAR),
                        now.get(Calendar.MONTH),
                        now.get(Calendar.DAY_OF_MONTH)
                    )
                    dialog.show()
                }
            } else {
                inputField.isFocusableInTouchMode = true
            }
        }
    }

    private fun formatIfNeeded(fieldId: FieldId, value: String): String {
        val digits = value.filter { it.isDigit() }
        // Маски применяются только к числовым полям, чтобы упростить ввод.
        return when (fieldId) {
            FieldId.PASSPORT_SERIES_NUMBER -> formatPassportSeriesNumber(digits)
            FieldId.PASSPORT_DEPT_CODE -> formatDeptCode(digits)
            FieldId.SNILS -> formatSnils(digits)
            FieldId.PHONE -> formatPhone(digits)
            else -> value
        }
    }

    private fun formatPassportSeriesNumber(digits: String): String {
        val d = digits.take(10)
        if (d.length <= 4) return d
        return d.substring(0, 4) + " " + d.substring(4)
    }

    private fun formatDeptCode(digits: String): String {
        val d = digits.take(6)
        if (d.length <= 3) return d
        return d.substring(0, 3) + "-" + d.substring(3)
    }

    private fun formatSnils(digits: String): String {
        val d = digits.take(11)
        val part1 = d.take(3)
        val part2 = d.drop(3).take(3)
        val part3 = d.drop(6).take(3)
        val part4 = d.drop(9).take(2)
        val sb = StringBuilder()
        if (part1.isNotEmpty()) sb.append(part1)
        if (part2.isNotEmpty()) sb.append("-").append(part2)
        if (part3.isNotEmpty()) sb.append("-").append(part3)
        if (part4.isNotEmpty()) sb.append(" ").append(part4)
        return sb.toString()
    }

    private fun formatPhone(digits: String): String {
        var d = digits
        if (d.startsWith("8")) d = d.drop(1)
        if (d.startsWith("7")) d = d.drop(1)
        d = d.take(10)
        if (d.isEmpty()) return ""
        val part1 = d.take(3)
        val part2 = d.drop(3).take(3)
        val part3 = d.drop(6).take(2)
        val part4 = d.drop(8).take(2)
        val sb = StringBuilder()
        sb.append("+7 ")
        if (part1.isNotEmpty()) sb.append(part1)
        if (part2.isNotEmpty()) sb.append(" ").append(part2)
        if (part3.isNotEmpty()) sb.append("-").append(part3)
        if (part4.isNotEmpty()) sb.append("-").append(part4)
        return sb.toString()
    }

    inner class CurrencyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val inputLayout: TextInputLayout = itemView.findViewById(R.id.input_layout)
        private val inputField: TextInputEditText = itemView.findViewById(R.id.input_field)
        private val currencySpinner: Spinner = itemView.findViewById(R.id.currency_spinner)
        private var textWatcher: TextWatcher? = null

        fun bind(def: FieldDefinition) {
            inputLayout.hint = itemView.context.getString(def.labelRes)
            inputField.inputType = def.inputType

            val currencies = Currency.entries.map { it.code }
            currencySpinner.adapter = ArrayAdapter(itemView.context, android.R.layout.simple_spinner_item, currencies).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }

            val current = viewModel.moneyValues[def.id]
            if (current != null) {
                inputField.setText(current.amount.toString())
                currencySpinner.setSelection(Currency.entries.indexOf(current.currency))
            }

            textWatcher?.let { inputField.removeTextChangedListener(it) }
            textWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    updateMoney(def)
                }
            }
            inputField.addTextChangedListener(textWatcher)
            currencySpinner.setOnItemSelectedListener(
                com.example.lean.ui.applications.SimpleItemSelectedListener { updateMoney(def) }
            )
        }

        private fun updateMoney(def: FieldDefinition) {
            val text = inputField.text?.toString().orEmpty()
            val amount = text.toDoubleOrNull() ?: 0.0
            val currency = Currency.entries[currencySpinner.selectedItemPosition]
            val moneyValue = MoneyValue(amount, currency)
            viewModel.setMoney(def.id, moneyValue)
            val result = Validation.validate(def.id, text, def.required)
            inputLayout.error = result.error
        }
    }
}
