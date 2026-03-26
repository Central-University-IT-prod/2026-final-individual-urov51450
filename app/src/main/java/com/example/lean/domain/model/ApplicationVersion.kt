package com.example.lean.domain.model

data class ApplicationVersion(
    val versionId: String,
    val applicationId: String,
    val createdAt: Long,
    val snapshot: LoanApplication,
    val changes: List<FieldChange>
)
