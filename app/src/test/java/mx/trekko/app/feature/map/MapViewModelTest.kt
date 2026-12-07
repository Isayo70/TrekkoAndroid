package mx.trekko.app.feature.map

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.trekko.app.common.UiState
import mx.trekko.app.data.fake.DemoData
import mx.trekko.app.data.fake.FakeCatalogRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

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
    fun loadMap_proyectaPinesEnRangoValidoYSeleccionaUnoPorDefecto() = runTest {
        val viewModel = MapViewModel(FakeCatalogRepository())

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        val content = (state as UiState.Success).data

        assertEquals(DemoData.pois.size, content.pins.size)
        assertNotNull(content.selectedPin)
        assertTrue(content.pins.all { it.normalizedX in 0.12f..0.88f })
        assertTrue(content.pins.all { it.normalizedY in 0.12f..0.88f })
    }

    @Test
    fun filtrosYSeleccionDePin_actualizanElMapa() = runTest {
        val viewModel = MapViewModel(FakeCatalogRepository())

        viewModel.onSelectMunicipality("asientos")
        val filtered = (viewModel.uiState.value as UiState.Success).data
        assertTrue(filtered.pins.isNotEmpty())
        assertTrue(filtered.pins.all { it.poi.municipioId == "asientos" })

        val targetId = filtered.pins.last().poi.id
        viewModel.onSelectPin(targetId)
        val afterSelect = (viewModel.uiState.value as UiState.Success).data
        assertEquals(targetId, afterSelect.selectedPin?.poi?.id)

        viewModel.clearFilters()
        val restored = (viewModel.uiState.value as UiState.Success).data
        assertEquals(DemoData.pois.size, restored.pins.size)
    }

    @Test
    fun projectPins_conUnSoloPoi_loCentraEnElLienzo() {
        val single = listOf(DemoData.pois.first())
        val projected = MapViewModel.projectPins(
            pois = single,
            categoryNames = DemoData.categories.associate { it.id to it.nombre },
            municipalityNames = DemoData.municipalities.associate { it.id to it.nombre }
        )

        assertEquals(1, projected.size)
        assertEquals(0.5f, projected.first().normalizedX, 0.001f)
        assertEquals(0.5f, projected.first().normalizedY, 0.001f)
    }
}