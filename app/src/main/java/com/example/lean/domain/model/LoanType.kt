package com.example.lean.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.lean.R

enum class LoanType(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int
) {
    CONSUMER(R.string.loan_consumer, R.drawable.ic_loan_consumer),
    MORTGAGE(R.string.loan_mortgage, R.drawable.ic_loan_mortgage),
    AUTO(R.string.loan_auto, R.drawable.ic_loan_auto),
    CREDIT_CARD(R.string.loan_credit_card, R.drawable.ic_loan_card),
    LEASING(R.string.loan_leasing, R.drawable.ic_loan_leasing);

    companion object {
        fun fromCode(code: String): LoanType =
            entries.firstOrNull { it.name == code } ?: CONSUMER
    }
}
