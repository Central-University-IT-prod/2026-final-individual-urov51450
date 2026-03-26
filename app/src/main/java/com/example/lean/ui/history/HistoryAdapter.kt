package com.example.lean.ui.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.domain.model.ApplicationVersion
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private val onDiff: (ApplicationVersion) -> Unit,
    private val onRestore: (ApplicationVersion) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    private val items = mutableListOf<ApplicationVersion>()
    private val formatter = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

    fun submit(list: List<ApplicationVersion>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history_version, parent, false)
        return ViewHolder(view, onDiff, onRestore, formatter)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(
        itemView: View,
        private val onDiff: (ApplicationVersion) -> Unit,
        private val onRestore: (ApplicationVersion) -> Unit,
        private val formatter: SimpleDateFormat
    ) : RecyclerView.ViewHolder(itemView) {
        private val date: TextView = itemView.findViewById(R.id.history_date)
        private val changes: TextView = itemView.findViewById(R.id.history_changes)
        private val diffButton: MaterialButton = itemView.findViewById(R.id.history_diff)
        private val restoreButton: MaterialButton = itemView.findViewById(R.id.history_restore)

        fun bind(item: ApplicationVersion) {
            date.text = formatter.format(Date(item.createdAt))
            changes.text = item.changes.joinToString("\n") { change ->
                val label = itemView.context.getString(change.fieldId.toLabelRes())
                when (change.type) {
                    com.example.lean.domain.model.ChangeType.ADDED -> "+ $label: ${change.newValue}"
                    com.example.lean.domain.model.ChangeType.REMOVED -> "- $label: ${change.oldValue}"
                    com.example.lean.domain.model.ChangeType.UPDATED -> "• $label: ${change.oldValue} → ${change.newValue}"
                }
            }.ifBlank { itemView.context.getString(R.string.history_no_changes) }

            diffButton.setOnClickListener { onDiff(item) }
            restoreButton.setOnClickListener { onRestore(item) }
        }
    }
}

private fun com.example.lean.domain.model.FieldId.toLabelRes(): Int = when (this) {
    com.example.lean.domain.model.FieldId.FULL_NAME -> R.string.field_full_name
    com.example.lean.domain.model.FieldId.LAST_NAME -> R.string.field_last_name
    com.example.lean.domain.model.FieldId.FIRST_NAME -> R.string.field_first_name
    com.example.lean.domain.model.FieldId.MIDDLE_NAME -> R.string.field_middle_name
    com.example.lean.domain.model.FieldId.PASSPORT_SERIES_NUMBER -> R.string.field_passport_series_number
    com.example.lean.domain.model.FieldId.PASSPORT_ISSUER -> R.string.field_passport_issuer
    com.example.lean.domain.model.FieldId.PASSPORT_DATE -> R.string.field_passport_date
    com.example.lean.domain.model.FieldId.PASSPORT_DEPT_CODE -> R.string.field_passport_dept_code
    com.example.lean.domain.model.FieldId.INN -> R.string.field_inn
    com.example.lean.domain.model.FieldId.ADDRESS -> R.string.field_address
    com.example.lean.domain.model.FieldId.SNILS -> R.string.field_snils
    com.example.lean.domain.model.FieldId.EMAIL -> R.string.field_email
    com.example.lean.domain.model.FieldId.PHONE -> R.string.field_phone
    com.example.lean.domain.model.FieldId.ORGANIZATION_NAME -> R.string.field_org_name
    com.example.lean.domain.model.FieldId.EMPLOYER_INN -> R.string.field_employer_inn
    com.example.lean.domain.model.FieldId.MONTHLY_INCOME -> R.string.field_monthly_income
    com.example.lean.domain.model.FieldId.DESIRED_AMOUNT -> R.string.field_desired_amount
    com.example.lean.domain.model.FieldId.TERM_MONTHS -> R.string.field_term_months
    com.example.lean.domain.model.FieldId.POSTAL_CODE -> R.string.field_postal_code
    com.example.lean.domain.model.FieldId.PURCHASE_ADDRESS -> R.string.field_purchase_address
    com.example.lean.domain.model.FieldId.CAR_BRAND -> R.string.field_car_brand
    com.example.lean.domain.model.FieldId.LEASING_OBJECT -> R.string.field_leasing_object
}
