package com.example.lean.ui.form

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.lean.R
import com.example.lean.data.repository.ApplicationsRepository
import com.example.lean.data.repository.DraftsRepository
import com.example.lean.domain.model.DraftApplication
import com.example.lean.domain.config.FormConfig
import com.example.lean.domain.model.LoanApplication
import com.example.lean.domain.model.LoanType
import com.example.lean.ui.preview.PreviewActivity
import com.example.lean.domain.util.Validation

class ApplicationFormActivity : AppCompatActivity() {
    private lateinit var viewModel: FormViewModel
    private lateinit var stepLabel: TextView
    private lateinit var titleLabel: TextView
    private lateinit var backButton: Button
    private lateinit var nextButton: Button

    private var editingId: String? = null
    private var draftId: String? = null
    private var draftStepIndex: Int = 0
    private var skipDraftSave: Boolean = false
    private var templateId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_application_form)

        viewModel = ViewModelProvider(this)[FormViewModel::class.java]
        stepLabel = findViewById(R.id.form_step)
        titleLabel = findViewById(R.id.form_title)
        backButton = findViewById(R.id.back_button)
        nextButton = findViewById(R.id.next_button)

        val type = LoanType.fromCode(intent.getStringExtra(EXTRA_LOAN_TYPE).orEmpty())
        editingId = intent.getStringExtra(EXTRA_APPLICATION_ID)
        draftId = intent.getStringExtra(EXTRA_DRAFT_ID)
        draftStepIndex = intent.getIntExtra(EXTRA_DRAFT_STEP, 0)
        templateId = intent.getStringExtra(EXTRA_TEMPLATE_ID)
        viewModel.setType(type)
        titleLabel.setText(type.titleRes)

        if (editingId != null) {
            val repo = ApplicationsRepository(this)
            repo.loadAll { list ->
                list.firstOrNull { it.id == editingId }?.let { app ->
                    viewModel.loadFrom(app)
                    titleLabel.setText(app.type.titleRes)
                    showStep(viewModel.stepIndex.value ?: 0)
                }
            }
        } else if (draftId != null) {
            val draftsRepo = DraftsRepository(this)
            draftsRepo.loadAll { list ->
                val draft = list.firstOrNull { it.application.id == draftId }
                if (draft != null) {
                    viewModel.loadFrom(draft.application)
                    showStep(draft.stepIndex)
                }
            }
        } else if (templateId != null) {
            val repo = ApplicationsRepository(this)
            repo.loadAll { list ->
                list.firstOrNull { it.id == templateId }?.let { app ->
                    viewModel.loadFrom(app)
                    viewModel.createdAt = null
                    viewModel.draftId = null
                    showStep(0)
                }
            }
        }

        backButton.setOnClickListener { goBack() }
        nextButton.setOnClickListener { goNext() }

        showStep(viewModel.stepIndex.value ?: draftStepIndex)
    }

    private fun showStep(index: Int) {
        viewModel.setStep(index)
        val total = viewModel.steps().size
        stepLabel.text = getString(R.string.step_of, index + 1, total)
        supportFragmentManager.beginTransaction()
            .replace(R.id.form_container, FormStepFragment.newInstance(index))
            .commit()
        backButton.isEnabled = true
        nextButton.text = if (index == total - 1) getString(R.string.preview) else getString(R.string.next)
    }

    private fun goBack() {
        val current = viewModel.stepIndex.value ?: 0
        if (current > 0) {
            showStep(current - 1)
        } else {
            finish()
        }
    }

    override fun onBackPressed() {
        goBack()
    }

    private fun goNext() {
        val current = viewModel.stepIndex.value ?: 0
        val total = viewModel.steps().size
        if (current < total - 1) {
            showStep(current + 1)
        } else {
            if (!validateAll()) {
                Toast.makeText(this, R.string.validation_failed, Toast.LENGTH_SHORT).show()
                return
            }
            val application = buildApplication()
            val intent = Intent(this, PreviewActivity::class.java)
            intent.putExtra(PreviewActivity.EXTRA_APPLICATION_ID, application.id)
            PreviewActivity.storeDraft(application)
            skipDraftSave = true
            startActivity(intent)
        }
    }

    private fun validateAll(): Boolean {
        val definitions = FormConfig.fieldsFor(viewModel.loanType)
        return definitions.all { def ->
            if (def.isCurrency) {
                val value = viewModel.moneyValues[def.id]?.amount?.toString().orEmpty()
                Validation.validate(def.id, value, def.required).isValid
            } else {
                val value = viewModel.fieldValues[def.id].orEmpty()
                Validation.validate(def.id, value, def.required).isValid
            }
        }
    }

    private fun buildApplication(): LoanApplication {
        val now = System.currentTimeMillis()
        val createdAt = viewModel.createdAt ?: now
        return LoanApplication(
            id = editingId ?: draftId ?: java.util.UUID.randomUUID().toString(),
            type = viewModel.loanType,
            createdAt = createdAt,
            updatedAt = now,
            fieldValues = viewModel.fieldValues.toMap(),
            moneyValues = viewModel.moneyValues.toMap()
        )
    }

    private fun buildSnapshot(): LoanApplication {
        val now = System.currentTimeMillis()
        val createdAt = viewModel.createdAt ?: now
        return LoanApplication(
            id = editingId ?: draftId ?: java.util.UUID.randomUUID().toString(),
            type = viewModel.loanType,
            createdAt = createdAt,
            updatedAt = now,
            fieldValues = viewModel.fieldValues.toMap(),
            moneyValues = viewModel.moneyValues.toMap()
        )
    }

    override fun onPause() {
        super.onPause()
        if (skipDraftSave) return
        if (editingId != null) return
        val hasAnyData = viewModel.fieldValues.values.any { it.isNotBlank() } ||
            viewModel.moneyValues.values.any { it.amount != 0.0 }
        if (!hasAnyData) return

        val draftApplication = buildSnapshot()
        val draft = DraftApplication(draftApplication, viewModel.stepIndex.value ?: 0)
        DraftsRepository(this).upsert(draft)
    }

    companion object {
        const val EXTRA_LOAN_TYPE = "extra_loan_type"
        const val EXTRA_APPLICATION_ID = "extra_application_id"
        const val EXTRA_DRAFT_ID = "extra_draft_id"
        const val EXTRA_DRAFT_STEP = "extra_draft_step"
        const val EXTRA_TEMPLATE_ID = "extra_template_id"
    }
}
