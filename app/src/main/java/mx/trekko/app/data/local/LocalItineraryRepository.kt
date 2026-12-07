package mx.trekko.app.data.local

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import mx.trekko.app.common.AppError
import mx.trekko.app.data.fake.DemoData
import mx.trekko.app.data.model.Itinerary
import mx.trekko.app.data.model.ItineraryStop
import mx.trekko.app.data.model.Poi
import mx.trekko.app.data.repository.CatalogFilters
import mx.trekko.app.data.repository.CatalogRepository
import mx.trekko.app.data.repository.ItineraryRepository
import mx.trekko.app.data.repository.ItineraryRequest

@Singleton
class LocalItineraryRepository @Inject constructor(
    private val itineraryDao: ItineraryDao,
    private val poiCacheDao: PoiCacheDao,
    private val catalogRepository: CatalogRepository
) : ItineraryRepository {

    override suspend fun generate(request: ItineraryRequest): Result<Itinerary> {
        val allPois = loadPoisWithOfflineFallback(request.municipioId)
        if (allPois.isEmpty()) {
            return Result.failure(AppError.NotFound())
        }

        // 1. Filtra por intereses si el usuario eligio alguno (si no hay coincidencias, usa todos los del municipio)
        val filtered = if (request.intereses.isNotEmpty()) {
            allPois.filter { it.categoriaId in request.intereses }.ifEmpty { allPois }
        } else {
            allPois
        }

        // 2. Puntuacion y ordenamiento por vecino mas cercano
        val remaining = filtered.sortedByDescending { scorePoi(it, request.intereses) }.toMutableList()
        val ordered = mutableListOf<Poi>()
        var totalCost = 0.0
        var totalMinutes = 0
        val maxMinutes = 8 * 60 // Jornada estandar de 1 dia (8 horas)

        while (remaining.isNotEmpty() && ordered.size < 5) {
            val next = if (ordered.isEmpty()) {
                remaining.first()
            } else {
                val last = ordered.last()
                remaining.minByOrNull { distanceKm(last.latitud, last.longitud, it.latitud, it.longitud) }
                    ?: remaining.first()
            }
            remaining.remove(next)

            val visitMinutes = if (next.duracionEstimadaMin > 0) next.duracionEstimadaMin else 60
            val travelMinutes = if (ordered.isEmpty()) 0 else {
                val km = distanceKm(ordered.last().latitud, ordered.last().longitud, next.latitud, next.longitud)
                ((km / 40.0) * 60.0).toInt().coerceIn(10, 45)
            }

            val fitsBudget = request.presupuesto <= 0.0 || (totalCost + next.costo) <= request.presupuesto
            val fitsTime = (totalMinutes + visitMinutes + travelMinutes) <= maxMinutes

            if (fitsBudget && fitsTime) {
                ordered.add(next)
                totalCost += next.costo
                totalMinutes += visitMinutes + travelMinutes
            }
        }

        // Si el presupuesto era muy bajo y no entro ninguno, toma el mas barato disponible
        if (ordered.isEmpty()) {
            val cheapest = filtered.minByOrNull { it.costo } ?: allPois.first()
            ordered.add(cheapest)
            totalCost = cheapest.costo
            totalMinutes = if (cheapest.duracionEstimadaMin > 0) cheapest.duracionEstimadaMin else 60
        }

        // 3. Construye paradas con horarios consecutivos desde las 09:00
        var currentMinuteOfDay = 9 * 60
        val stops = ordered.mapIndexed { index, poi ->
            val startHour = formatTime(currentMinuteOfDay)
            val duration = if (poi.duracionEstimadaMin > 0) poi.duracionEstimadaMin else 60
            currentMinuteOfDay += duration + 20 // 20 min de traslado estimado
            ItineraryStop(
                poiId = poi.id,
                dia = 1,
                orden = index + 1,
                horaInicio = startHour,
                duracionMin = duration,
                costo = poi.costo,
                poiNombre = poi.nombre,
                poiDescripcion = poi.descripcion,
                poiFoto = poi.fotos.firstOrNull().orEmpty(),
                latitud = poi.latitud,
                longitud = poi.longitud
            )
        }

        val municipalityName = DemoData.municipalities
            .firstOrNull { it.id == request.municipioId }?.nombre ?: "Aguascalientes"
        val now = System.currentTimeMillis()
        val itinerary = Itinerary(
            id = "itin-${UUID.randomUUID().toString().take(8)}",
            userId = request.userId,
            titulo = "Escapada a $municipalityName",
            descripcion = "Itinerario optimizado con ${stops.size} paradas en $municipalityName.",
            municipioId = request.municipioId,
            fecha = request.fecha,
            dias = 1,
            presupuesto = request.presupuesto,
            intereses = request.intereses,
            paradas = stops,
            costoTotal = stops.sumOf { it.costo },
            duracionTotalMin = totalMinutes,
            origen = "generado",
            offlinePackStatus = "descargado",
            creadoEn = now,
            actualizadoEn = now
        )

        // Guarda automaticamente en Room para que este disponible sin conexion
        itineraryDao.upsert(itinerary.toEntity())
        return Result.success(itinerary)
    }

    override suspend fun save(itinerary: Itinerary): Result<String> = runCatching {
        itineraryDao.upsert(itinerary.toEntity())
        itinerary.id
    }

    override fun observeSaved(): Flow<List<Itinerary>> =
        itineraryDao.observeAll().map { entities -> entities.map { it.toModel() } }

    override suspend fun getById(id: String): Itinerary? =
        itineraryDao.getById(id)?.toModel()

    suspend fun delete(id: String) {
        itineraryDao.deleteById(id)
    }

    private suspend fun loadPoisWithOfflineFallback(municipioId: String): List<Poi> {
        val remote = runCatching {
            catalogRepository.observePois(CatalogFilters(municipioId = municipioId)).first()
        }.getOrDefault(emptyList())

        if (remote.isNotEmpty()) {
            poiCacheDao.upsertAll(remote.map { it.toCacheEntity() })
            return remote
        }

        val cached = poiCacheDao.getByMunicipality(municipioId).map { it.toModel() }
        if (cached.isNotEmpty()) return cached

        // Respaldo final con DemoData si la cache local estaba vacia
        val fallback = DemoData.pois.filter { it.municipioId == municipioId }
        if (fallback.isNotEmpty()) {
            poiCacheDao.upsertAll(fallback.map { it.toCacheEntity() })
        }
        return fallback
    }

    private fun scorePoi(poi: Poi, intereses: List<String>): Double {
        val interestBonus = if (poi.categoriaId in intereses) 2.0 else 0.0
        val priceBonus = if (poi.costo <= 100.0) 0.5 else 0.0
        return poi.calificacion + interestBonus + priceBonus
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun formatTime(totalMinutes: Int): String {
        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        return "%02d:%02d".format(h, m)
    }
}