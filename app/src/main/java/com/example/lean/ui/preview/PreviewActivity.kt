package com.example.lean.ui.preview

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.data.repository.ApplicationsRepository
import com.example.lean.data.repository.DraftsRepository
import com.example.lean.data.repository.HistoryRepository
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.config.FormConfig
import com.example.lean.domain.model.LoanApplication
import com.example.lean.data.remote.CurrencyRatesClient
import com.example.lean.ui.common.TableRowAdapter
import com.example.lean.ui.common.TableRowItem
import com.example.lean.MainActivity
import com.example.lean.domain.util.FormatUtils
import com.example.lean.domain.util.DiffUtils

class PreviewActivity : AppCompatActivity() {
    private val ratesClient = CurrencyRatesClient()
    private lateinit var adapter: TableRowAdapter
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_preview)

        val applicationId = intent.getStringExtra(EXTRA_APPLICATION_ID).orEmpty()
        val application = DraftStore.get(applicationId)

        if (application == null) {
            finish()
            return
        }

        val title = findViewById<TextView>(R.id.preview_title)
        title.setText(application.type.titleRes)

        progress = findViewById(R.id.preview_progress)

        val list = findViewById<RecyclerView>(R.id.preview_table)
        adapter = TableRowAdapter()
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        findViewById<Button>(R.id.preview_back).setOnClickListener { finish() }
        findViewById<Button>(R.id.preview_save).setOnClickListener {
            val appsRepo = ApplicationsRepository(this)
            val historyRepo = HistoryRepository(this)
            appsRepo.loadAll { list ->
                val previous = list.firstOrNull { it.id == application.id }
                val changes = DiffUtils.diff(previous, application)
                val version = com.example.lean.domain.model.ApplicationVersion(
                    versionId = historyRepo.newVersionId(),
                    applicationId = application.id,
                    createdAt = System.currentTimeMillis(),
                    snapshot = application,
                    changes = changes
                )
                appsRepo.upsert(application) {
                    historyRepo.append(version) {
                        DraftsRepository(this).delete(application.id)
                        DraftStore.remove(application.id)
                        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(intent)
                        finish()
                    }
                }
            }
        }

        render(application)
    }

    private fun render(application: LoanApplication) {
        val definitions = FormConfig.fieldsFor(application.type)
        val rows = mutableListOf<TableRowItem>()
        val moneyFields = definitions.filter { it.isCurrency }.map { it.id }
        val converted = mutableMapOf<FieldId, Long>()
        var pending = moneyFields.size

        fun buildRows() {
            rows.clear()
            definitions.forEach { def ->
                val label = getString(def.labelRes)
                val value = if (def.isCurrency) {
                    val money = application.moneyValues[def.id]
                    formatMoneyDisplay(money, converted[def.id])
                } else {
                    application.fieldValues[def.id].orEmpty()
                }
                rows.add(TableRowItem(label, value))
            }
            adapter.submit(rows)
        }

        buildRows()
        if (moneyFields.isEmpty()) return

        progress.visibility = View.VISIBLE
        moneyFields.forEach { fieldId ->
            val money = application.moneyValues[fieldId]
            if (money == null) {
                pending--
                buildRows()
                if (pending == 0) {
                    progress.visibility = View.GONE
                }
                return@forEach
            }
            ratesClient.getRateToRub(money.currency) { rate ->
                if (rate != null) {
                    val amount = money.amount * rate
                    // Бизнес‑правило: доход округляем вниз, сумму кредита — вверх.
                    val rounded = if (fieldId == FieldId.MONTHLY_INCOME) {
                        kotlin.math.floor(amount).toLong()
                    } else {
                        kotlin.math.ceil(amount).toLong()
                    }
                    converted[fieldId] = rounded
                }
                pending--
                buildRows()
                if (pending == 0) {
                    progress.visibility = View.GONE
                }
            }
        }
    }

    private fun formatMoneyDisplay(money: com.example.lean.domain.model.MoneyValue?, rubValue: Long?): String {
        if (money == null) return ""
        val base = FormatUtils.formatMoney(money)
        return if (money.currency == com.example.lean.domain.model.Currency.RUB) {
            base
        } else {
            // Показываем исходную валюту с приблизительным значением в рублях.
            val approx = rubValue?.let { FormatUtils.formatRubles(it) } ?: "..."
            "$base (≈ $approx)"
        }
    }

    companion object {
        const val EXTRA_APPLICATION_ID = "extra_application_id"

        fun storeDraft(application: LoanApplication) {
            DraftStore.put(application)
        }
    }


    private object DraftStore {
        private val drafts = mutableMapOf<String, LoanApplication>()

        fun put(application: LoanApplication) {
            // Временное in‑memory хранилище между формой и предпросмотром.
            drafts[application.id] = application
        }

        fun get(id: String): LoanApplication? = drafts[id]

        fun remove(id: String) {
            drafts.remove(id)
        }
    }
}
