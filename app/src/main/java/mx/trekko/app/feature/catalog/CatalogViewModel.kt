package mx.trekko.app.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.trekko.app.common.UiState
import mx.trekko.app.data.model.Poi
import mx.trekko.app.data.repository.CatalogFilters
import mx.trekko.app.data.repository.CatalogRepository

private data class CatalogQueryState(
    val searchQuery: String = "",
    val municipalityId: String? = null,
    val categoryId: String? = null,
    val budgetFilter: CatalogBudgetFilter = CatalogBudgetFilter.ALL,
    val sortOption: CatalogSortOption = CatalogSortOption.RATING_DESC
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<CatalogContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<CatalogContent>> = _uiState.asStateFlow()

    private val queryState = MutableStateFlow(CatalogQueryState())
    private var loadJob: Job? = null

    init {
        loadCatalog()
    }

    fun loadCatalog() {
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

                queryState
                    .flatMapLatest { state ->
                        val repoFilters = CatalogFilters(
                            municipioId = state.municipalityId,
                            categoriaId = state.categoryId,
                            maxCosto = state.budgetFilter.maxCost,
                            texto = ""
                        )
                        catalogRepository.observePois(repoFilters).map { rawPois ->
                            val filtered = applyLocalFiltersAndSort(
                                pois = rawPois,
                                state = state,
                                municipalityNames = municipalityNames,
                                categoryNames = categoryNames
                            )
                            CatalogContent(
                                municipalities = municipalities,
                                categories = categories,
                                selectedMunicipalityId = state.municipalityId,
                                selectedCategoryId = state.categoryId,
                                budgetFilter = state.budgetFilter,
                                sortOption = state.sortOption,
                                searchQuery = state.searchQuery,
                                pois = filtered,
                                categoryNames = categoryNames,
                                municipalityNames = municipalityNames
                            )
                        }
                    }
                    .catch { error ->
                        _uiState.value = UiState.Error(
                            message = error.message ?: "No se pudo cargar el directorio."
                        )
                    }
                    .collect { content ->
                        _uiState.value = if (content.pois.isEmpty() && !content.hasActiveFilters) {
                            UiState.Empty
                        } else {
                            UiState.Success(content)
                        }
                    }
            } catch (error: Exception) {
                _uiState.value = UiState.Error(
                    message = error.message ?: "No se pudo cargar el directorio."
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        queryState.update { it.copy(searchQuery = query) }
    }

    fun onSelectMunicipality(municipalityId: String?) {
        queryState.update { current ->
            val next = if (current.municipalityId == municipalityId) null else municipalityId
            current.copy(municipalityId = next)
        }
    }

    fun onSelectCategory(categoryId: String?) {
        queryState.update { current ->
            val next = if (current.categoryId == categoryId) null else categoryId
            current.copy(categoryId = next)
        }
    }

    fun onSelectBudget(budgetFilter: CatalogBudgetFilter) {
        queryState.update { current ->
            val next = if (current.budgetFilter == budgetFilter) {
                CatalogBudgetFilter.ALL
            } else {
                budgetFilter
            }
            current.copy(budgetFilter = next)
        }
    }

    fun onSelectSort(sortOption: CatalogSortOption) {
        queryState.update { it.copy(sortOption = sortOption) }
    }

    fun clearFilters() {
        queryState.update {
            CatalogQueryState(sortOption = it.sortOption)
        }
    }

    private fun applyLocalFiltersAndSort(
        pois: List<Poi>,
        state: CatalogQueryState,
        municipalityNames: Map<String, String>,
        categoryNames: Map<String, String>
    ): List<Poi> {
        val query = state.searchQuery.trim()
        val filtered = pois
            .filter { it.publicado }
            .filter { poi ->
                val matchesBudget = state.budgetFilter.maxCost == null ||
                        poi.costo <= state.budgetFilter.maxCost
                val matchesQuery = query.isBlank() ||
                        poi.nombre.contains(query, ignoreCase = true) ||
                        poi.descripcion.contains(query, ignoreCase = true) ||
                        poi.direccion.contains(query, ignoreCase = true) ||
                        municipalityNames[poi.municipioId].orEmpty().contains(query, ignoreCase = true) ||
                        categoryNames[poi.categoriaId].orEmpty().contains(query, ignoreCase = true)
                matchesBudget && matchesQuery
            }

        return when (state.sortOption) {
            CatalogSortOption.RATING_DESC -> filtered.sortedWith(
                compareByDescending<Poi> { it.calificacion }.thenBy { it.nombre }
            )

            CatalogSortOption.COST_ASC -> filtered.sortedWith(
                compareBy<Poi> { it.costo }.thenBy { it.nombre }
            )

            CatalogSortOption.NAME_ASC -> filtered.sortedBy { it.nombre }
        }
    }
}