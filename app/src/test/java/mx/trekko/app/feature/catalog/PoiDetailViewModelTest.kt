package mx.trekko.app.feature.catalog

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PoiDetailViewModelTest {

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
    fun loadPoi_existente_emiteDetalleYRelacionadosDelMismoMunicipio() = runTest {
        val viewModel = PoiDetailViewModel(FakeCatalogRepository())

        viewModel.loadPoi("poi-presa-calles")

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        val data = (state as UiState.Success).data

        assertEquals("Presa Plutarco Elías Calles", data.poi.nombre)
        assertEquals("San José de Gracia", data.municipalityName)
        assertEquals("Aventura", data.categoryName)
        assertTrue(data.relatedPois.isNotEmpty())
        assertTrue(data.relatedPois.none { it.id == data.poi.id })
        assertTrue(data.relatedPois.all { it.municipioId == "sjg" })
    }

    @Test
    fun loadPoi_inexistente_emiteError() = runTest {
        val viewModel = PoiDetailViewModel(FakeCatalogRepository())

        viewModel.loadPoi("poi-que-no-existe")

        assertTrue(viewModel.uiState.value is UiState.Error)
    }

    @Test
    fun poiContactHelper_construyeUrisYFormatosCorrectamente() {
        assertEquals("tel:4491234567", PoiContactHelper.buildPhoneUri("449-123-4567"))
        assertNull(PoiContactHelper.buildPhoneUri("12345"))

        val waLocal = PoiContactHelper.buildWhatsAppUri("4491234567", "Presa Malpaso")
        assertNotNull(waLocal)
        assertTrue(waLocal!!.startsWith("https://wa.me/524491234567?text="))

        val waIntl = PoiContactHelper.buildWhatsAppUri("524491234567", "Presa Malpaso")
        assertNotNull(waIntl)
        assertTrue(waIntl!!.startsWith("https://wa.me/524491234567?text="))

        val geo = PoiContactHelper.buildGeoUri(22.14, -102.43, "Presa Calles")
        assertTrue(geo.startsWith("geo:22.14,-102.43?q=22.14,-102.43("))

        assertEquals("Gratis", PoiContactHelper.formatPoiCost(0.0, "Gratis"))
        assertTrue(PoiContactHelper.formatPoiCost(1500.0, "/ noche").endsWith("/ noche"))

        val hospedaje = DemoData.pois.first { it.categoriaId == "hospedaje" }
        assertEquals("Estancia libre", PoiContactHelper.formatPoiDuration(hospedaje))
    }
}