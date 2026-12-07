package mx.trekko.app.feature.map

import mx.trekko.app.data.model.Category
import mx.trekko.app.data.model.Municipality
import mx.trekko.app.data.model.Poi

data class MapPinUi(
    val poi: Poi,
    val categoryName: String,
    val municipalityName: String,
    val normalizedX: Float,
    val normalizedY: Float
)

data class MapContent(
    val isNativeMapEnabled: Boolean = false,
    val municipalities: List<Municipality> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedMunicipalityId: String? = null,
    val selectedCategoryId: String? = null,
    val pins: List<MapPinUi> = emptyList(),
    val selectedPinId: String? = null
) {
    val selectedPin: MapPinUi?
        get() = pins.firstOrNull { it.poi.id == selectedPinId } ?: pins.firstOrNull()

    val hasActiveFilters: Boolean
        get() = selectedMunicipalityId != null || selectedCategoryId != null
}