package mx.trekko.app.feature.catalog

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.trekko.app.common.UiState
import mx.trekko.app.data.fake.FakeCatalogRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadCatalog_cargaPoisMunicipiosYCategoriasOrdenadosPorCalificacion() = runTest {
        val viewModel = CatalogViewModel(FakeCatalogRepository())

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        val content = (state as UiState.Success).data

        assertTrue(content.pois.isNotEmpty())
        assertTrue(content.municipalities.isNotEmpty())
        assertTrue(content.categories.isNotEmpty())

        val ratings = content.pois.map { it.calificacion }
        assertEquals(ratings.sortedDescending(), ratings)
    }

    @Test
    fun filtrosPorMunicipioCategoriaPresupuestoYTexto_filtranYSeLimpianCorrectamente() = runTest {
        val viewModel = CatalogViewModel(FakeCatalogRepository())

        viewModel.onSelectMunicipality("cal")
        val byMunicipality = (viewModel.uiState.value as UiState.Success).data
        assertTrue(byMunicipality.pois.isNotEmpty())
        assertTrue(byMunicipality.pois.all { it.municipioId == "cal" })

        viewModel.onSelectCategory("gastronomia")
        val byCategory = (viewModel.uiState.value as UiState.Success).data
        assertTrue(byCategory.pois.isNotEmpty())
        assertTrue(byCategory.pois.all { it.categoriaId == "gastronomia" && it.municipioId == "cal" })

        viewModel.onSelectBudget(CatalogBudgetFilter.FREE)
        val freeCalvilloFood = (viewModel.uiState.value as UiState.Success).data
        assertTrue(freeCalvilloFood.pois.isEmpty())
        assertTrue(freeCalvilloFood.hasActiveFilters)

        viewModel.clearFilters()
        val restored = (viewModel.uiState.value as UiState.Success).data
        assertFalse(restored.hasActiveFilters)
        assertTrue(restored.pois.isNotEmpty())

        viewModel.onSearchQueryChange("Malpaso")
        val searchResult = (viewModel.uiState.value as UiState.Success).data
        assertEquals(1, searchResult.pois.size)
        assertEquals("poi-presa-malpaso", searchResult.pois.first().id)
    }

    @Test
    fun onSelectSort_ordenaPorCostoYNombre() = runTest {
        val viewModel = CatalogViewModel(FakeCatalogRepository())

        viewModel.onSelectSort(CatalogSortOption.COST_ASC)
        val byCost = (viewModel.uiState.value as UiState.Success).data.pois.map { it.costo }
        assertEquals(byCost.sorted(), byCost)

        viewModel.onSelectSort(CatalogSortOption.NAME_ASC)
        val byName = (viewModel.uiState.value as UiState.Success).data.pois.map { it.nombre }
        assertEquals(byName.sorted(), byName)
    }
}