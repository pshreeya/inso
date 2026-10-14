package com.example.inso.ui.scan

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.inso.InsoApp
import com.example.inso.data.IngredientRepository
import com.example.inso.data.TextRecognition
import com.example.inso.domain.ExtractIngredients
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ScanViewModel(
    private val savedState: SavedStateHandle,
    private val textRecognition: TextRecognition,
    private val extractIngredients: ExtractIngredients,
    private val repository: IngredientRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val _preview = MutableStateFlow<Bitmap?>(null)
    val preview: StateFlow<Bitmap?> = _preview.asStateFlow()

    var photoUri: String?
        get() = savedState[KEY_PHOTO_URI]
        set(value) { savedState[KEY_PHOTO_URI] = value }

    private var lastCroppedPath: String?
        get() = savedState[KEY_CROPPED_PATH]
        set(value) { savedState[KEY_CROPPED_PATH] = value }

    private var scanJob: Job? = null

    fun onImageCropped(path: String) {
        lastCroppedPath = path
        scanJob?.cancel() // a new scan replaces any scan still running
        scanJob = viewModelScope.launch {
            try {
                _uiState.value = ScanUiState.Working(ScanStep.READING_LABEL)
                val bitmap = textRecognition.loadScaledBitmap(path)
                _preview.value = bitmap
                val ocrText = textRecognition.recognize(bitmap)

                val block = extractIngredients(ocrText)
                if (block == null) {
                    _uiState.value = ScanUiState.Error(ScanError.NO_INGREDIENTS, canRetry = false)
                    return@launch
                }

                _uiState.value = ScanUiState.Working(ScanStep.ANALYZING)
                _uiState.value = ScanUiState.Success(repository.analyzeAndSave(block))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scan failed", e)
                val errMsg = e.message?.takeIf { it.isNotBlank() }
                _uiState.value = ScanUiState.Error(ScanError.ANALYSIS_FAILED, canRetry = true, message = errMsg)
            }
        }
    }

    fun onRetryClicked() {
        lastCroppedPath?.let(::onImageCropped)
    }

    companion object {
        private const val TAG = "ScanViewModel"
        private const val KEY_PHOTO_URI = "photo_uri"
        private const val KEY_CROPPED_PATH = "cropped_path"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as InsoApp).container
                ScanViewModel(
                    createSavedStateHandle(),
                    container.textRecognition,
                    container.extractIngredients,
                    container.repository
                )
            }
        }
    }
}