package mx.trekko.app.feature.catalog

import mx.trekko.app.data.model.Category
import mx.trekko.app.data.model.Municipality
import mx.trekko.app.data.model.Poi

enum class CatalogBudgetFilter(val label: String, val maxCost: Double?) {
    ALL("Cualquier costo", null),
    FREE("Gratis", 0.0),
    UP_TO_100("Hasta $100", 100.0),
    UP_TO_200("Hasta $200", 200.0),
    UP_TO_500("Hasta $500", 500.0)
}

enum class CatalogSortOption(val label: String) {
    RATING_DESC("Mejor calificados"),
    COST_ASC("Menor costo"),
    NAME_ASC("Nombre A–Z")
}

data class CatalogContent(
    val municipalities: List<Municipality> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedMunicipalityId: String? = null,
    val selectedCategoryId: String? = null,
    val budgetFilter: CatalogBudgetFilter = CatalogBudgetFilter.ALL,
    val sortOption: CatalogSortOption = CatalogSortOption.RATING_DESC,
    val searchQuery: String = "",
    val pois: List<Poi> = emptyList(),
    val categoryNames: Map<String, String> = emptyMap(),
    val municipalityNames: Map<String, String> = emptyMap()
) {
    val hasActiveFilters: Boolean
        get() = selectedMunicipalityId != null ||
                selectedCategoryId != null ||
                budgetFilter != CatalogBudgetFilter.ALL ||
                searchQuery.isNotBlank()
}

data class PoiDetailContent(
    val poi: Poi,
    val categoryName: String,
    val municipalityName: String,
    val relatedPois: List<Poi> = emptyList()
)