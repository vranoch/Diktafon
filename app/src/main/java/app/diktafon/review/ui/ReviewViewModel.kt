package app.diktafon.review.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.diktafon.deletion.domain.DataDeletionRepository
import app.diktafon.export.domain.DocumentFormatter
import app.diktafon.structuring.domain.StructuredDocumentRepository
import app.diktafon.structuring.domain.TemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val repository: StructuredDocumentRepository,
    private val templateRepository: TemplateRepository,
    private val deletionRepository: DataDeletionRepository,
    private val documentFormatter: DocumentFormatter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    fun load(documentId: Long, transcriptText: String) {
        _uiState.update { it.copy(documentId = documentId, transcriptText = transcriptText) }
        viewModelScope.launch {
            combine(
                repository.observeById(documentId),
                templateRepository.observeApprovedCatalog(),
            ) { document, catalog -> document to catalog }.collect { (document, catalog) ->
                if (document == null) return@collect
                // Katalog nese jen posledni verzi kazde sablony - pokud mezitim vznikla novejsi
                // verze (napr. pretvorenim poli pri "odvozeni sablony z textu"), muze mit jina
                // sadu technickych klicu nez verze, kterou byl tento dokument skutecne
                // zpracovan. Proto se vzdy nejdriv zkusi dohledat presne ta puvodni verze -
                // teprve kdyz uz neexistuje (smazana), pouzije se alespon posledni dostupna,
                // jinak by popisky poli spadly na technicky klic (viz FR-TPL-003, aktualizace
                // 2026-12-31).
                val template = templateRepository.observeVersions(document.templateId).first()
                    .find { it.version == document.templateVersion }
                    ?: catalog.find { it.id == document.templateId }
                _uiState.update { state ->
                    state.copy(
                        recordingId = document.recordingId,
                        fields = document.fields,
                        fieldLabels = template?.fields?.associate { it.key to it.label } ?: emptyMap(),
                        missingRequiredFields = document.missingRequiredFields,
                        isApproved = document.isApproved,
                        formattedPreview = template?.let { documentFormatter.format(document, it) } ?: "",
                    )
                }
            }
        }
    }

    fun onFieldChanged(name: String, newValue: String) {
        _uiState.update { it.copy(fields = it.fields + (name to newValue)) }
    }

    fun saveChanges() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.updateFields(state.documentId, state.fields)
        }
    }

    fun approve() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.updateFields(state.documentId, state.fields)
            repository.approve(state.documentId)
        }
    }

    fun discardConversion() {
        val recordingId = _uiState.value.recordingId
        viewModelScope.launch {
            deletionRepository.deleteStructuredDocumentsForRecording(recordingId)
            _uiState.update { it.copy(isDiscarded = true) }
        }
    }
}
