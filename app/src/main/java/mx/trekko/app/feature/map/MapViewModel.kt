package mx.trekko.app.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.trekko.app.BuildConfig
import mx.trekko.app.common.UiState
import mx.trekko.app.data.model.Poi
import mx.trekko.app.data.repository.CatalogFilters
import mx.trekko.app.data.repository.CatalogRepository

private data class MapFilters(
    val municipalityId: String? = null,
    val categoryId: String? = null
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<MapContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<MapContent>> = _uiState.asStateFlow()

    private val filters = MutableStateFlow(MapFilters())
    private val selectedPinId = MutableStateFlow<String?>(null)
    private var loadJob: Job? = null

    init {
        loadMap()
    }

    fun loadMap() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val municipalities = catalogRepository.getMunicipalities()
                    .filter { it.activo }
                    .sortedBy { it.orden }
                val categories = catalogRepository.getCategories()
                    .filter { it.activo }
                    .sortedBy { it.orden }

                val municipalityNames = municipalities.associate { it.id to it.nombre }
                val categoryNames = categories.associate { it.id to it.nombre }

                combine(
                    catalogRepository.observePois(CatalogFilters()),
                    filters,
                    selectedPinId
                ) { allPois, currentFilters, selectedId ->
                    val filteredPois = allPois
                        .filter { it.publicado }
                        .filter { poi ->
                            val matchesMun = currentFilters.municipalityId == null ||
                                    poi.municipioId == currentFilters.municipalityId
                            val matchesCat = currentFilters.categoryId == null ||
                                    poi.categoriaId == currentFilters.categoryId
                            matchesMun && matchesCat
                        }
                        .sortedBy { it.nombre }

                    val pins = projectPins(
                        pois = filteredPois,
                        categoryNames = categoryNames,
                        municipalityNames = municipalityNames
                    )

                    val effectiveSelectedId = selectedId
                        ?.takeIf { id -> pins.any { it.poi.id == id } }
                        ?: pins.firstOrNull()?.poi?.id

                    MapContent(
                        isNativeMapEnabled = BuildConfig.MAP_ENABLED,
                        municipalities = municipalities,
                        categories = categories,
                        selectedMunicipalityId = currentFilters.municipalityId,
                        selectedCategoryId = currentFilters.categoryId,
                        pins = pins,
                        selectedPinId = effectiveSelectedId
                    )
                }.catch { error ->
                    _uiState.value = UiState.Error(
                        message = error.message ?: "No se pudieron cargar las ubicaciones."
                    )
                }.collect { content ->
                    _uiState.value = if (content.pins.isEmpty() && !content.hasActiveFilters) {
                        UiState.Empty
                    } else {
                        UiState.Success(content)
                    }
                }
            } catch (error: Exception) {
                _uiState.value = UiState.Error(
                    message = error.message ?: "No se pudieron cargar las ubicaciones."
                )
            }
        }
    }

    fun onSelectMunicipality(municipalityId: String?) {
        filters.update { current ->
            val next = if (current.municipalityId == municipalityId) null else municipalityId
            current.copy(municipalityId = next)
        }
    }

    fun onSelectCategory(categoryId: String?) {
        filters.update { current ->
            val next = if (current.categoryId == categoryId) null else categoryId
            current.copy(categoryId = next)
        }
    }

    fun onSelectPin(poiId: String) {
        selectedPinId.value = poiId
    }

    fun clearFilters() {
        filters.value = MapFilters()
    }

    companion object {
        private const val EDGE_PADDING = 0.12f
        private const val USABLE_SPAN = 1f - (EDGE_PADDING * 2f)

        fun projectPins(
            pois: List<Poi>,
            categoryNames: Map<String, String>,
            municipalityNames: Map<String, String>
        ): List<MapPinUi> {
            if (pois.isEmpty()) return emptyList()

            val minLat = pois.minOf { it.latitud }
            val maxLat = pois.maxOf { it.latitud }
            val minLng = pois.minOf { it.longitud }
            val maxLng = pois.maxOf { it.longitud }

            val latSpan = maxLat - minLat
            val lngSpan = maxLng - minLng

            return pois.map { poi ->
                val rawX = if (lngSpan == 0.0) {
                    0.5f
                } else {
                    ((poi.longitud - minLng) / lngSpan).toFloat()
                }
                // En pantalla Y crece hacia abajo, por eso el norte (maxLat) queda arriba
                val rawY = if (latSpan == 0.0) {
                    0.5f
                } else {
                    ((maxLat - poi.latitud) / latSpan).toFloat()
                }

                MapPinUi(
                    poi = poi,
                    categoryName = categoryNames[poi.categoriaId] ?: poi.categoriaId,
                    municipalityName = municipalityNames[poi.municipioId] ?: poi.municipioId,
                    normalizedX = EDGE_PADDING + rawX.coerceIn(0f, 1f) * USABLE_SPAN,
                    normalizedY = EDGE_PADDING + rawY.coerceIn(0f, 1f) * USABLE_SPAN
                )
            }
        }
    }
}