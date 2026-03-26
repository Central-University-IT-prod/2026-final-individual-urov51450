package com.example.lean.ui.history

import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.data.repository.ApplicationsRepository
import com.example.lean.data.repository.HistoryRepository
import com.example.lean.domain.model.ApplicationVersion
import com.example.lean.domain.util.DiffUtils

class ApplicationHistoryActivity : AppCompatActivity() {
    private lateinit var adapter: HistoryAdapter
    private lateinit var progress: ProgressBar
    private lateinit var historyRepo: HistoryRepository
    private lateinit var applicationsRepo: ApplicationsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_application_history)

        val applicationId = intent.getStringExtra(EXTRA_APPLICATION_ID).orEmpty()
        historyRepo = HistoryRepository(this)
        applicationsRepo = ApplicationsRepository(this)

        progress = findViewById(R.id.history_progress)
        adapter = HistoryAdapter(
            onDiff = { version -> showDiff(version) },
            onRestore = { version -> restoreVersion(version) }
        )

        findViewById<RecyclerView>(R.id.history_list).apply {
            layoutManager = LinearLayoutManager(this@ApplicationHistoryActivity)
            adapter = this@ApplicationHistoryActivity.adapter
        }

        findViewById<Button>(R.id.history_back).setOnClickListener { finish() }

        loadHistory(applicationId)
    }

    private fun loadHistory(applicationId: String) {
        progress.visibility = View.VISIBLE
        historyRepo.getByApplication(applicationId) { versions ->
            adapter.submit(versions)
            progress.visibility = View.GONE
        }
    }

    private fun showDiff(version: ApplicationVersion) {
        val message = version.changes.joinToString("\n") { change ->
            val label = getString(change.fieldId.toLabelRes())
            when (change.type) {
                com.example.lean.domain.model.ChangeType.ADDED -> "+ $label: ${change.newValue}"
                com.example.lean.domain.model.ChangeType.REMOVED -> "- $label: ${change.oldValue}"
                com.example.lean.domain.model.ChangeType.UPDATED -> "• $label: ${change.oldValue} → ${change.newValue}"
            }
        }.ifBlank { getString(R.string.history_no_changes) }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.history_diff_title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.ok), null)
            .show()
    }

    private fun restoreVersion(version: ApplicationVersion) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.history_restore_title))
            .setMessage(getString(R.string.history_restore_message))
            .setPositiveButton(getString(R.string.history_restore)) { _, _ ->
                val historyRepo = HistoryRepository(this)
                applicationsRepo.loadAll { list ->
                    val previous = list.firstOrNull { it.id == version.applicationId }
                    val changes = com.example.lean.domain.util.DiffUtils.diff(previous, version.snapshot)
                    // Восстановление фиксируем как новую версию, чтобы история не терялась.
                    val newVersion = com.example.lean.domain.model.ApplicationVersion(
                        versionId = historyRepo.newVersionId(),
                        applicationId = version.applicationId,
                        createdAt = System.currentTimeMillis(),
                        snapshot = version.snapshot,
                        changes = changes
                    )
                    applicationsRepo.upsert(version.snapshot) {
                        historyRepo.append(newVersion) {
                            Toast.makeText(this, R.string.history_restored, Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    companion object {
        const val EXTRA_APPLICATION_ID = "extra_application_id"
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
