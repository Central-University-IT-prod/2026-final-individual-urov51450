package com.example.lean.ui.view

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.data.repository.ApplicationsRepository
import com.example.lean.data.export.ImportExportService
import com.example.lean.domain.model.Currency
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.config.FormConfig
import com.example.lean.domain.model.LoanApplication
import com.example.lean.domain.model.LoanType
import com.example.lean.data.remote.CurrencyRatesClient
import com.example.lean.ui.common.TableRowAdapter
import com.example.lean.ui.common.TableRowItem
import com.example.lean.ui.form.ApplicationFormActivity
import com.example.lean.ui.history.ApplicationHistoryActivity
import com.example.lean.data.local.prefs.FavoriteApplicationsStore
import com.example.lean.domain.util.FormatUtils
import kotlin.math.ceil
import kotlin.math.floor
import com.example.lean.domain.util.LoanCalculator

class ApplicationViewActivity : AppCompatActivity() {
    private val ratesClient = CurrencyRatesClient()
    private lateinit var mainAdapter: TableRowAdapter
    private lateinit var compareAdapter: TableRowAdapter
    private lateinit var progress: ProgressBar
    private val exportService = ImportExportService()
    private var currentApplication: LoanApplication? = null
    private lateinit var favoritesStore: FavoriteApplicationsStore
    private var favoriteIds: Set<String> = emptySet()

    private val exportJsonLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val app = currentApplication ?: return@registerForActivityResult
        uri?.let {
            contentResolver.openOutputStream(it)?.use { stream ->
                exportService.exportJson(listOf(app), stream)
            }
            Toast.makeText(this, R.string.export_single_success, Toast.LENGTH_SHORT).show()
        }
    }

    private val exportCsvLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val app = currentApplication ?: return@registerForActivityResult
        uri?.let {
            contentResolver.openOutputStream(it)?.use { stream ->
                exportService.exportCsv(listOf(app), stream)
            }
            Toast.makeText(this, R.string.export_single_success, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_application_view)

        val applicationId = intent.getStringExtra(EXTRA_APPLICATION_ID).orEmpty()
        val repo = ApplicationsRepository(this)
        favoritesStore = FavoriteApplicationsStore(this)
        favoriteIds = favoritesStore.get()

        mainAdapter = TableRowAdapter()
        compareAdapter = TableRowAdapter()

        findViewById<RecyclerView>(R.id.view_table).apply {
            layoutManager = LinearLayoutManager(this@ApplicationViewActivity)
            adapter = mainAdapter
        }
        findViewById<RecyclerView>(R.id.compare_table).apply {
            layoutManager = LinearLayoutManager(this@ApplicationViewActivity)
            adapter = compareAdapter
        }
        progress = findViewById(R.id.view_progress)

        findViewById<Button>(R.id.view_back).setOnClickListener { finish() }

        repo.loadAll { list ->
            val application = list.firstOrNull { it.id == applicationId } ?: run {
                finish()
                return@loadAll
            }
            findViewById<TextView>(R.id.view_title).setText(application.type.titleRes)
            currentApplication = application
            updateFavoriteButton(application.id)
            findViewById<Button>(R.id.view_edit).setOnClickListener {
                val intent = Intent(this, ApplicationFormActivity::class.java)
                intent.putExtra(ApplicationFormActivity.EXTRA_LOAN_TYPE, application.type.name)
                intent.putExtra(ApplicationFormActivity.EXTRA_APPLICATION_ID, application.id)
                startActivity(intent)
            }
            findViewById<Button>(R.id.view_history).setOnClickListener {
                val intent = Intent(this, ApplicationHistoryActivity::class.java)
                intent.putExtra(ApplicationHistoryActivity.EXTRA_APPLICATION_ID, application.id)
                startActivity(intent)
            }
            findViewById<ImageButton>(R.id.view_favorite).setOnClickListener {
                favoriteIds = favoritesStore.toggle(application.id)
                updateFavoriteButton(application.id)
            }
            findViewById<Button>(R.id.view_export).setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle(getString(R.string.export_single))
                    .setItems(arrayOf(getString(R.string.export_json_one), getString(R.string.export_csv_one))) { _, which ->
                        if (which == 0) {
                            exportJsonLauncher.launch("application_${application.id}.json")
                        } else {
                            exportCsvLauncher.launch("application_${application.id}.csv")
                        }
                    }
                    .show()
            }
            render(application, list)
        }
    }

    private fun updateFavoriteButton(applicationId: String) {
        val isFavorite = favoriteIds.contains(applicationId)
        val icon = if (isFavorite) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off
        val tint = if (isFavorite) R.color.brand_accent else R.color.brand_text_secondary
        findViewById<ImageButton>(R.id.view_favorite).setImageResource(icon)
        findViewById<ImageButton>(R.id.view_favorite).setColorFilter(
            androidx.core.content.ContextCompat.getColor(this, tint)
        )
    }

    private fun render(application: LoanApplication, all: List<LoanApplication>) {
        progress.visibility = View.VISIBLE
        val type = application.type
        val definitions = FormConfig.fieldsFor(type)
        val sameType = all.filter { it.type == type }

        // Show immediately with original currency values, update later when rates resolve.
        val initialRows = mutableListOf<TableRowItem>()
        definitions.forEach { def ->
            val label = getString(def.labelRes)
            val value = if (def.isCurrency) {
                formatMoneyDisplay(application.moneyValues[def.id], null)
            } else {
                application.fieldValues[def.id].orEmpty()
            }
            initialRows.add(TableRowItem(label, value))
        }
        mainAdapter.submit(initialRows)

        resolveRates(application, sameType) { convertedCurrent, convertedAll ->
            val rows = mutableListOf<TableRowItem>()
            definitions.forEach { def ->
                val label = getString(def.labelRes)
                val value = if (def.isCurrency) {
                    formatMoneyDisplay(application.moneyValues[def.id], convertedCurrent[def.id])
                } else {
                    application.fieldValues[def.id].orEmpty()
                }
                rows.add(TableRowItem(label, value))
            }

            if (type != LoanType.CREDIT_CARD) {
                val income = convertedCurrent[FieldId.MONTHLY_INCOME] ?: 0L
                val amount = convertedCurrent[FieldId.DESIRED_AMOUNT] ?: 0L
                val term = application.fieldValues[FieldId.TERM_MONTHS]?.toIntOrNull() ?: 0
                val probability = calculateProbability(income.toDouble(), amount.toDouble(), term)
                rows.add(
                    TableRowItem(
                        getString(R.string.probability),
                        probability.label,
                        probability.colorRes
                    )
                )
            }

            mainAdapter.submit(rows)
            compareAdapter.submit(buildComparison(type, convertedAll, convertedCurrent))
            progress.visibility = View.GONE
        }
    }

    private fun resolveRates(
        current: LoanApplication,
        all: List<LoanApplication>,
        callback: (Map<FieldId, Long>, List<Map<FieldId, Long>>) -> Unit
    ) {
        val currencies = mutableSetOf<Currency>()
        (listOf(current) + all).forEach { app ->
            app.moneyValues.values.forEach { currencies.add(it.currency) }
        }
        currencies.remove(Currency.RUB)

        val rates = mutableMapOf<Currency, Double>()
        if (currencies.isEmpty()) {
            callback(convert(current, rates), all.map { convert(it, rates) })
            return
        }
        var pending = currencies.size
        currencies.forEach { currency ->
            ratesClient.getRateToRub(currency) { rate ->
                if (rate != null) rates[currency] = rate
                pending--
                if (pending == 0) {
                    callback(convert(current, rates), all.map { convert(it, rates) })
                }
            }
        }
    }

    private fun convert(application: LoanApplication, rates: Map<Currency, Double>): Map<FieldId, Long> {
        val result = mutableMapOf<FieldId, Long>()
        application.moneyValues.forEach { (fieldId, money) ->
            if (money.currency == Currency.RUB) {
                // Бизнес‑правило: доход округляем вниз, сумму кредита — вверх.
                val rounded = if (fieldId == FieldId.MONTHLY_INCOME) floor(money.amount) else ceil(money.amount)
                result[fieldId] = rounded.toLong()
                return@forEach
            }
            val rate = rates[money.currency] ?: return@forEach
            val amount = money.amount * rate
            // Бизнес‑правило: доход округляем вниз, сумму кредита — вверх.
            val rounded = if (fieldId == FieldId.MONTHLY_INCOME) floor(amount) else ceil(amount)
            result[fieldId] = rounded.toLong()
        }
        return result
    }

    private fun calculateProbability(income: Double, amount: Double, termMonths: Int): Probability {
        if (income <= 0 || amount <= 0 || termMonths <= 0) return Probability.LOW
        val payment = LoanCalculator.monthlyPayment(amount, termMonths, 0.10)
        val ratio = LoanCalculator.probabilityRatio(income, payment)
        // Пороговые значения: <=40% высокая, 40–50% средняя, >50% низкая.
        return when {
            ratio <= 40 -> Probability.HIGH
            ratio <= 50 -> Probability.MEDIUM
            else -> Probability.LOW
        }
    }

    private fun buildComparison(
        type: LoanType,
        allConverted: List<Map<FieldId, Long>>,
        currentConverted: Map<FieldId, Long>
    ): List<TableRowItem> {
        val incomeList = allConverted.mapNotNull { it[FieldId.MONTHLY_INCOME] }
        val amountList = allConverted.mapNotNull { it[FieldId.DESIRED_AMOUNT] }

        val avgIncome = if (incomeList.isNotEmpty()) incomeList.sum() / incomeList.size else 0L
        val avgAmount = if (amountList.isNotEmpty()) amountList.sum() / amountList.size else 0L

        val rows = mutableListOf<TableRowItem>()
        rows.add(TableRowItem(getString(R.string.compare_avg_income), FormatUtils.formatRubles(avgIncome)))
        rows.add(TableRowItem(getString(R.string.compare_your_income), FormatUtils.formatRubles(currentConverted[FieldId.MONTHLY_INCOME] ?: 0L)))
        if (type != LoanType.CREDIT_CARD) {
            rows.add(TableRowItem(getString(R.string.compare_avg_amount), FormatUtils.formatRubles(avgAmount)))
            rows.add(TableRowItem(getString(R.string.compare_your_amount), FormatUtils.formatRubles(currentConverted[FieldId.DESIRED_AMOUNT] ?: 0L)))
        }
        return rows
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

    enum class Probability(val label: String, val colorRes: Int) {
        HIGH("Высокая", R.color.probability_high),
        MEDIUM("Средняя", R.color.probability_medium),
        LOW("Низкая", R.color.probability_low)
    }

    companion object {
        const val EXTRA_APPLICATION_ID = "extra_application_id"
    }
}
