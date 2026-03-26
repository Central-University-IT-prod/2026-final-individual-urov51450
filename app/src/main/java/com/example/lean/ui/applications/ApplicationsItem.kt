package com.example.lean.ui.applications

import com.example.lean.domain.model.DraftApplication
import com.example.lean.domain.model.LoanApplication

sealed class ApplicationsItem {
    data class Saved(val application: LoanApplication, val isFavorite: Boolean) : ApplicationsItem()
    data class Draft(val draft: DraftApplication) : ApplicationsItem()
}
