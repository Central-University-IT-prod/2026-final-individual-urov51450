package com.example.lean.ui.applications

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import com.google.android.material.bottomsheet.BottomSheetDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.data.repository.DraftsRepository
import com.example.lean.data.export.ImportExportService
import com.example.lean.data.local.prefs.FavoriteApplicationsStore
import com.example.lean.domain.model.DraftApplication
import com.example.lean.domain.model.LoanApplication
import com.example.lean.domain.model.LoanType
import com.example.lean.ui.form.ApplicationFormActivity
import com.example.lean.ui.view.ApplicationViewActivity
import java.util.concurrent.Executors

class ApplicationsFragment : Fragment() {
    private lateinit var viewModel: ApplicationsViewModel
    private lateinit var adapter: ApplicationsAdapter
    private lateinit var list: RecyclerView
    private val importExportService = ImportExportService()
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private var filterIndex: Int = 0
    private var statusIndex: Int = 0
    private var sortNewest: Boolean = true
    private var allApps: List<LoanApplication> = emptyList()
    private var allDrafts: List<DraftApplication> = emptyList()
    private var hasAnimatedIn: Boolean = false
    // Заявки и черновики грузятся параллельно; пустое состояние показываем только после обоих.
    private var appsLoaded: Boolean = false
    private var draftsLoaded: Boolean = false

    private val importJsonLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { importFile(it, true) }
    }

    private val importCsvLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { importFile(it, false) }
    }

    private val exportJsonLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { exportFile(it, true) }
    }

    private val exportCsvLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { exportFile(it, false) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_applications, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[ApplicationsViewModel::class.java]
        list = view.findViewById(R.id.applications_list)
        val emptyState = view.findViewById<TextView>(R.id.empty_state)
        val progress = view.findViewById<ProgressBar>(R.id.progress)

        adapter = ApplicationsAdapter(
            onClick = { item ->
                when (item) {
                    is ApplicationsItem.Saved -> {
                        val intent = Intent(requireContext(), ApplicationViewActivity::class.java)
                        intent.putExtra(ApplicationViewActivity.EXTRA_APPLICATION_ID, item.application.id)
                        startActivity(intent)
                    }
                    is ApplicationsItem.Draft -> {
                        val intent = Intent(requireContext(), ApplicationFormActivity::class.java)
                        intent.putExtra(ApplicationFormActivity.EXTRA_LOAN_TYPE, item.draft.application.type.name)
                        intent.putExtra(ApplicationFormActivity.EXTRA_DRAFT_ID, item.draft.application.id)
                        intent.putExtra(ApplicationFormActivity.EXTRA_DRAFT_STEP, item.draft.stepIndex)
                        startActivity(intent)
                    }
                }
            },
            onDelete = { item ->
                when (item) {
                    is ApplicationsItem.Saved -> viewModel.delete(item.application.id)
                    is ApplicationsItem.Draft -> DraftsRepository(requireContext()).delete(item.draft.application.id) {
                        loadDrafts()
                    }
                }
            }
        )
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter
        list.alpha = 0f

        setupButtons(view)

        viewModel.applications.observe(viewLifecycleOwner) { apps ->
            allApps = apps
            appsLoaded = true
            renderList(emptyState)
        }
        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            progress.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.loadAll()
        loadDrafts()
    }

    override fun onResume() {
        super.onResume()
        appsLoaded = false
        draftsLoaded = false
        viewModel.loadAll()
        loadDrafts()
    }

    private fun setupButtons(view: View) {
        view.findViewById<Button>(R.id.sort_button).setOnClickListener {
            showSortSheet()
        }
        view.findViewById<Button>(R.id.actions_button).setOnClickListener { anchor ->
            val menu = PopupMenu(requireContext(), anchor)
            menu.menuInflater.inflate(R.menu.menu_applications_actions, menu.menu)
            menu.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_import_json -> importJsonLauncher.launch(arrayOf("application/json"))
                    R.id.action_import_csv -> importCsvLauncher.launch(arrayOf("text/csv"))
                    R.id.action_export_json -> exportJsonLauncher.launch("applications.json")
                    R.id.action_export_csv -> exportCsvLauncher.launch("applications.csv")
                }
                true
            }
            menu.show()
        }
    }

    private fun showSortSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val sheet = layoutInflater.inflate(R.layout.bottom_sheet_sort, null)
        dialog.setContentView(sheet)

        val filterSpinner = sheet.findViewById<Spinner>(R.id.sheet_filter)
        val statusSpinner = sheet.findViewById<Spinner>(R.id.sheet_status)
        val sortSpinner = sheet.findViewById<Spinner>(R.id.sheet_sort)

        val filterItems = mutableListOf(getString(R.string.filter_all))
        LoanType.entries.forEach { filterItems.add(getString(it.titleRes)) }
        filterSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, filterItems).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        filterSpinner.setSelection(filterIndex)

        val statusItems = listOf(
            getString(R.string.status_all),
            getString(R.string.status_sent),
            getString(R.string.status_draft),
            getString(R.string.status_favorite)
        )
        statusSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, statusItems).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        statusSpinner.setSelection(statusIndex)

        val sortItems = listOf(getString(R.string.sort_newest), getString(R.string.sort_oldest))
        sortSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, sortItems).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        sortSpinner.setSelection(if (sortNewest) 0 else 1)

        sheet.findViewById<Button>(R.id.sheet_cancel).setOnClickListener { dialog.dismiss() }
        sheet.findViewById<Button>(R.id.sheet_apply).setOnClickListener {
            filterIndex = filterSpinner.selectedItemPosition
            statusIndex = statusSpinner.selectedItemPosition
            sortNewest = sortSpinner.selectedItemPosition == 0
            renderList(view?.findViewById(R.id.empty_state))
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun loadDrafts() {
        DraftsRepository(requireContext()).loadAll { drafts ->
            allDrafts = drafts
            draftsLoaded = true
            renderList(view?.findViewById(R.id.empty_state))
        }
    }

    private fun renderList(emptyState: TextView?) {
        val filterType = if (filterIndex == 0) null else LoanType.entries[filterIndex - 1]

        val items = mutableListOf<ApplicationsItem>()
        val favorites = FavoriteApplicationsStore(requireContext()).get()
        if (statusIndex == 0 || statusIndex == 1 || statusIndex == 3) {
            val apps = if (filterType == null) allApps else allApps.filter { it.type == filterType }
            apps.forEach { app ->
                val isFav = favorites.contains(app.id)
                if (statusIndex == 3 && !isFav) return@forEach
                items.add(ApplicationsItem.Saved(app, isFav))
            }
        }
        if (statusIndex == 0 || statusIndex == 2) {
            val drafts = if (filterType == null) allDrafts else allDrafts.filter { it.application.type == filterType }
            drafts.forEach { items.add(ApplicationsItem.Draft(it)) }
        }

        val sorted = if (sortNewest) {
            items.sortedByDescending { item ->
                when (item) {
                    is ApplicationsItem.Saved -> item.application.updatedAt
                    is ApplicationsItem.Draft -> item.draft.application.updatedAt
                }
            }
        } else {
            items.sortedBy { item ->
                when (item) {
                    is ApplicationsItem.Saved -> item.application.updatedAt
                    is ApplicationsItem.Draft -> item.draft.application.updatedAt
                }
            }
        }

        val ordered = sorted.sortedWith(compareByDescending<ApplicationsItem> {
            it is ApplicationsItem.Saved && it.isFavorite
        })

        adapter.submit(ordered)
        // Избегаем краткого "мигания" пустого состояния при подгрузке данных.
        val ready = appsLoaded && draftsLoaded
        emptyState?.visibility = if (ready && ordered.isEmpty()) View.VISIBLE else View.GONE
        if (ordered.isNotEmpty() && !hasAnimatedIn) {
            hasAnimatedIn = true
            list.animate().alpha(1f).setDuration(180).start()
        } else if (ordered.isEmpty()) {
            list.alpha = 1f
        }
    }

    private fun importFile(uri: Uri, isJson: Boolean) {
        viewModel.setLoading(true)
        ioExecutor.execute {
            val current = viewModel.getAll().toMutableList()
            val imported = requireContext().contentResolver.openInputStream(uri)?.use { stream ->
                if (isJson) importExportService.importJson(stream) else importExportService.importCsv(stream)
            } ?: emptyList()
            imported.forEach { app ->
                val index = current.indexOfFirst { it.id == app.id }
                if (index >= 0) current[index] = app else current.add(app)
            }
            requireActivity().runOnUiThread {
                viewModel.replaceAll(current)
                Toast.makeText(requireContext(), getString(R.string.import_success, imported.size), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportFile(uri: Uri, isJson: Boolean) {
        viewModel.setLoading(true)
        ioExecutor.execute {
            val current = viewModel.getAll()
            requireContext().contentResolver.openOutputStream(uri)?.use { stream ->
                if (isJson) {
                    importExportService.exportJson(current, stream)
                } else {
                    importExportService.exportCsv(current, stream)
                }
            }
            requireActivity().runOnUiThread {
                viewModel.setLoading(false)
                Toast.makeText(requireContext(), getString(R.string.export_success, current.size), Toast.LENGTH_SHORT).show()
            }
        }
    }
}
