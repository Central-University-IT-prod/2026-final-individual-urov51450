package com.example.lean.ui.applications

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.lean.data.repository.ApplicationsRepository
import com.example.lean.domain.model.LoanApplication
import com.example.lean.domain.model.LoanType

class ApplicationsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ApplicationsRepository(application)
    private val _applications = MutableLiveData<List<LoanApplication>>(emptyList())
    private var allApplications: List<LoanApplication> = emptyList()
    private var currentFilter: LoanType? = null
    private var sortNewest: Boolean = true
    private val _loading = MutableLiveData(false)

    val applications: LiveData<List<LoanApplication>> = _applications
    val loading: LiveData<Boolean> = _loading

    fun getAll(): List<LoanApplication> = allApplications

    fun setLoading(value: Boolean) {
        _loading.value = value
    }

    fun loadAll() {
        _loading.value = true
        repository.loadAll { list ->
            allApplications = list
            applyFilterAndSort()
            _loading.value = false
        }
    }

    fun delete(id: String) {
        _loading.value = true
        repository.delete(id) { loadAll() }
    }

    fun replaceAll(list: List<LoanApplication>) {
        _loading.value = true
        repository.saveAll(list) { loadAll() }
    }

    fun filterAndSort(filter: LoanType?, sortNewest: Boolean) {
        currentFilter = filter
        this.sortNewest = sortNewest
        applyFilterAndSort()
    }

    private fun applyFilterAndSort() {
        val filtered = if (currentFilter == null) allApplications else allApplications.filter { it.type == currentFilter }
        val sorted = if (sortNewest) {
            filtered.sortedByDescending { it.updatedAt }
        } else {
            filtered.sortedBy { it.updatedAt }
        }
        _applications.value = sorted
    }
}
