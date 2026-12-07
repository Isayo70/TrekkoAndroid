package mx.trekko.app.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import mx.trekko.app.common.UiState
import mx.trekko.app.data.repository.CatalogFilters
import mx.trekko.app.data.repository.CatalogRepository

@HiltViewModel
class PoiDetailViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<PoiDetailContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<PoiDetailContent>> = _uiState.asStateFlow()

    private var currentPoiId: String? = null
    private var loadJob: Job? = null

    fun loadPoi(poiId: String) {
        if (poiId.isBlank()) {
            _uiState.value = UiState.Error("Identificador de lugar inválido.")
            return
        }
        if (currentPoiId == poiId && _uiState.value is UiState.Success) return
        currentPoiId = poiId
        fetchPoi(poiId)
    }

    fun retry() {
        val id = currentPoiId ?: return
        fetchPoi(id)
    }

    private fun fetchPoi(poiId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = UiState.Loading
            val poiResult = catalogRepository.getPoi(poiId)
            val poi = poiResult.getOrElse { error ->
                _uiState.value = UiState.Error(
                    message = error.message ?: "No encontramos la información de este lugar."
                )
                return@launch
            }

            if (!poi.publicado) {
                _uiState.value = UiState.Error("Este lugar ya no está disponible.")
                return@launch
            }

            try {
                val categoryNames = catalogRepository.getCategories()
                    .associate { it.id to it.nombre }
                val municipalityNames = catalogRepository.getMunicipalities()
                    .associate { it.id to it.nombre }

                val relatedPois = runCatching {
                    catalogRepository
                        .observePois(CatalogFilters(municipioId = poi.municipioId))
                        .first()
                        .filter { it.publicado && it.id != poi.id }
                        .sortedByDescending { it.calificacion }
                        .take(3)
                }.getOrDefault(emptyList())

                _uiState.value = UiState.Success(
                    PoiDetailContent(
                        poi = poi,
                        categoryName = categoryNames[poi.categoriaId] ?: poi.categoriaId,
                        municipalityName = municipalityNames[poi.municipioId] ?: poi.municipioId,
                        relatedPois = relatedPois
                    )
                )
            } catch (error: Exception) {
                _uiState.value = UiState.Error(
                    message = error.message ?: "No se pudieron cargar los detalles del lugar."
                )
            }
        }
    }
}