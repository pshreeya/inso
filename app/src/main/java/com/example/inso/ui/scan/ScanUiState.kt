package com.example.inso.ui.scan

import androidx.annotation.StringRes
import com.example.inso.R
import com.example.inso.data.model.IngredientDetails

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Working(val step: ScanStep) : ScanUiState
    data class Success(val ingredients: List<IngredientDetails>) : ScanUiState
    data class Error(val reason: ScanError, val canRetry: Boolean, val message: String? = null) : ScanUiState
}

enum class ScanStep(@StringRes val labelRes: Int) {
    READING_LABEL(R.string.step_reading_label),
    ANALYZING(R.string.step_analyzing)
}

enum class ScanError(@StringRes val messageRes: Int) {
    NO_INGREDIENTS(R.string.error_no_ingredients),
    ANALYSIS_FAILED(R.string.error_analysis_failed)
}