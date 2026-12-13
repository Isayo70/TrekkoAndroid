package mx.trekko.app.data.remote

import java.util.Date
import mx.trekko.app.data.repository.CatalogFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreMappersTest {

    @Test
    fun `toEpochMillis convierte Date, Number y valores nulos`() {
        val date = Date(1_760_000_000_000L)
        assertEquals(1_760_000_000_000L, FirestoreMappers.toEpochMillis(date))
        assertEquals(1_760_000_123_000L, FirestoreMappers.toEpochMillis(1_760_000_123_000L))
        assertEquals(0L, FirestoreMappers.toEpochMillis(null))
    }

    @Test
    fun `mapToPoi asigna id de documento y campos del contrato`() {
        val poi = FirestoreMappers.mapToPoi(
            id = "poi-presa-calles",
            data = mapOf(
                "nombre" to "Presa Plutarco Elías Calles",
                "categoriaId" to "aventura",
                "municipioId" to "sjg",
                "descripcion" to "Paseo y miradores alrededor de la presa.",
                "direccion" to "Presa Calles, San José de Gracia",
                "latitud" to 22.14,
                "longitud" to -102.43,
                "costo" to 40,
                "unidadCosto" to "promedio",
                "duracionEstimadaMin" to 120,
                "calificacion" to 4.7,
                "publicado" to true,
                "destacado" to true,
                "creadoEn" to Date(1_760_000_000_000L)
            )
        )

        assertEquals("poi-presa-calles", poi.id)
        assertEquals("sjg", poi.municipioId)
        assertEquals(40.0, poi.costo, 0.01)
        assertEquals(120, poi.duracionEstimadaMin)
        assertTrue(poi.destacado)
        assertEquals(1_760_000_000_000L, poi.creadoEn)
    }

    @Test
    fun `matchesCatalogFilters aplica municipio, categoria, costo maximo y texto`() {
        val poi = FirestoreMappers.mapToPoi(
            id = "poi-fonda-rosa",
            data = mapOf(
                "nombre" to "Fonda Rosa",
                "categoriaId" to "gastronomia",
                "municipioId" to "cal",
                "descripcion" to "Cocina tradicional de Calvillo con guayaba.",
                "direccion" to "Centro de Calvillo",
                "costo" to 180.0,
                "publicado" to true
            )
        )

        assertTrue(
            FirestoreMappers.matchesCatalogFilters(
                poi,
                CatalogFilters(
                    municipioId = "cal",
                    categoriaId = "gastronomia",
                    maxCosto = 200.0,
                    texto = "guayaba"
                )
            )
        )
        assertFalse(
            FirestoreMappers.matchesCatalogFilters(
                poi,
                CatalogFilters(maxCosto = 100.0)
            )
        )
        assertFalse(
            FirestoreMappers.matchesCatalogFilters(
                poi,
                CatalogFilters(municipioId = "sjg")
            )
        )
    }

    @Test
    fun `mapToItinerary reconstruye paradas snapshot y datos principales`() {
        val itinerary = FirestoreMappers.mapToItinerary(
            id = "iti_u1_001",
            data = mapOf(
                "userId" to "u1",
                "titulo" to "Escapada a Calvillo",
                "municipioId" to "cal",
                "dias" to 1,
                "presupuesto" to 500.0,
                "costoTotal" to 350.0,
                "duracionTotalMin" to 240,
                "origen" to "generado",
                "offlinePackStatus" to "descargado",
                "paradas" to listOf(
                    mapOf(
                        "poiId" to "poi-fonda-rosa",
                        "dia" to 1,
                        "orden" to 1,
                        "horaInicio" to "09:00",
                        "duracionMin" to 60,
                        "costo" to 180.0,
                        "poiNombre" to "Fonda Rosa"
                    )
                )
            )
        )

        assertEquals("iti_u1_001", itinerary.id)
        assertEquals(1, itinerary.paradas.size)
        assertEquals("Fonda Rosa", itinerary.paradas.first().poiNombre)
        assertEquals("descargado", itinerary.offlinePackStatus)
    }
}
