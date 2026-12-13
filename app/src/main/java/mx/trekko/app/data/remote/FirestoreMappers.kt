package mx.trekko.app.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import java.util.Date
import mx.trekko.app.data.model.Category
import mx.trekko.app.data.model.Itinerary
import mx.trekko.app.data.model.ItineraryStop
import mx.trekko.app.data.model.Municipality
import mx.trekko.app.data.model.Poi
import mx.trekko.app.data.model.Route
import mx.trekko.app.data.repository.CatalogFilters

object FirestoreMappers {

    fun toEpochMillis(value: Any?): Long = when (value) {
        is Timestamp -> value.toDate().time
        is Date -> value.time
        is Number -> value.toLong()
        else -> 0L
    }

    fun mapToCategory(id: String, data: Map<String, Any?>): Category = Category(
        id = id,
        nombre = data["nombre"] as? String ?: "",
        icono = data["icono"] as? String ?: "",
        orden = (data["orden"] as? Number)?.toInt() ?: 0,
        activo = data["activo"] as? Boolean ?: true
    )

    fun mapToMunicipality(id: String, data: Map<String, Any?>): Municipality = Municipality(
        id = id,
        nombre = data["nombre"] as? String ?: "",
        latitud = (data["latitud"] as? Number)?.toDouble() ?: 0.0,
        longitud = (data["longitud"] as? Number)?.toDouble() ?: 0.0,
        estado = data["estado"] as? String ?: "",
        activo = data["activo"] as? Boolean ?: true,
        orden = (data["orden"] as? Number)?.toInt() ?: 0
    )

    fun mapToPoi(id: String, data: Map<String, Any?>): Poi = Poi(
        id = id,
        nombre = data["nombre"] as? String ?: "",
        categoriaId = data["categoriaId"] as? String ?: "",
        municipioId = data["municipioId"] as? String ?: "",
        descripcion = data["descripcion"] as? String ?: "",
        direccion = data["direccion"] as? String ?: "",
        latitud = (data["latitud"] as? Number)?.toDouble() ?: 0.0,
        longitud = (data["longitud"] as? Number)?.toDouble() ?: 0.0,
        horario = data["horario"] as? String ?: "",
        costo = (data["costo"] as? Number)?.toDouble() ?: 0.0,
        unidadCosto = data["unidadCosto"] as? String ?: "promedio",
        duracionEstimadaMin = (data["duracionEstimadaMin"] as? Number)?.toInt() ?: 0,
        telefono = data["telefono"] as? String ?: "",
        whatsapp = data["whatsapp"] as? String ?: "",
        fotos = (data["fotos"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        calificacion = (data["calificacion"] as? Number)?.toDouble() ?: 0.0,
        autorNombre = data["autorNombre"] as? String ?: "",
        autorHandle = data["autorHandle"] as? String ?: "",
        publicado = data["publicado"] as? Boolean ?: true,
        destacado = data["destacado"] as? Boolean ?: false,
        creadoEn = toEpochMillis(data["creadoEn"]),
        actualizadoEn = toEpochMillis(data["actualizadoEn"])
    )

    fun mapToStop(data: Map<*, *>): ItineraryStop = ItineraryStop(
        poiId = data["poiId"] as? String ?: "",
        dia = (data["dia"] as? Number)?.toInt() ?: 1,
        orden = (data["orden"] as? Number)?.toInt() ?: 0,
        horaInicio = data["horaInicio"] as? String ?: "09:00",
        duracionMin = (data["duracionMin"] as? Number)?.toInt() ?: 0,
        costo = (data["costo"] as? Number)?.toDouble() ?: 0.0,
        poiNombre = data["poiNombre"] as? String ?: "",
        poiDescripcion = data["poiDescripcion"] as? String ?: "",
        poiFoto = data["poiFoto"] as? String ?: "",
        latitud = (data["latitud"] as? Number)?.toDouble() ?: 0.0,
        longitud = (data["longitud"] as? Number)?.toDouble() ?: 0.0,
        nota = data["nota"] as? String ?: ""
    )

    fun stopToMap(stop: ItineraryStop): Map<String, Any> = mapOf(
        "poiId" to stop.poiId,
        "dia" to stop.dia,
        "orden" to stop.orden,
        "horaInicio" to stop.horaInicio,
        "duracionMin" to stop.duracionMin,
        "costo" to stop.costo,
        "poiNombre" to stop.poiNombre,
        "poiDescripcion" to stop.poiDescripcion,
        "poiFoto" to stop.poiFoto,
        "latitud" to stop.latitud,
        "longitud" to stop.longitud,
        "nota" to stop.nota
    )

    fun mapToRoute(id: String, data: Map<String, Any?>): Route = Route(
        id = id,
        titulo = data["titulo"] as? String ?: "",
        descripcion = data["descripcion"] as? String ?: "",
        categoriaId = data["categoriaId"] as? String ?: "",
        municipioId = data["municipioId"] as? String ?: "",
        dias = (data["dias"] as? Number)?.toInt() ?: 1,
        duracionMin = (data["duracionMin"] as? Number)?.toInt() ?: 0,
        duracionMaxMin = (data["duracionMaxMin"] as? Number)?.toInt(),
        costoTotal = (data["costoTotal"] as? Number)?.toDouble() ?: 0.0,
        calificacion = (data["calificacion"] as? Number)?.toDouble() ?: 0.0,
        autorNombre = data["autorNombre"] as? String ?: "",
        autorHandle = data["autorHandle"] as? String ?: "",
        portadaUrl = data["portadaUrl"] as? String ?: "",
        paradas = (data["paradas"] as? List<*>)
            ?.mapNotNull { (it as? Map<*, *>)?.let(::mapToStop) }
            ?: emptyList(),
        tipo = data["tipo"] as? String ?: "trekko_original",
        publicado = data["publicado"] as? Boolean ?: true,
        creadoEn = toEpochMillis(data["creadoEn"]),
        actualizadoEn = toEpochMillis(data["actualizadoEn"])
    )

    fun mapToItinerary(id: String, data: Map<String, Any?>): Itinerary = Itinerary(
        id = id,
        userId = data["userId"] as? String ?: "",
        routeId = data["routeId"] as? String,
        titulo = data["titulo"] as? String ?: "",
        descripcion = data["descripcion"] as? String ?: "",
        municipioId = data["municipioId"] as? String ?: "",
        fecha = toEpochMillis(data["fecha"]),
        dias = (data["dias"] as? Number)?.toInt() ?: 1,
        presupuesto = (data["presupuesto"] as? Number)?.toDouble() ?: 0.0,
        intereses = (data["intereses"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        paradas = (data["paradas"] as? List<*>)
            ?.mapNotNull { (it as? Map<*, *>)?.let(::mapToStop) }
            ?: emptyList(),
        costoTotal = (data["costoTotal"] as? Number)?.toDouble() ?: 0.0,
        duracionTotalMin = (data["duracionTotalMin"] as? Number)?.toInt() ?: 0,
        origen = data["origen"] as? String ?: "generado",
        offlinePackStatus = data["offlinePackStatus"] as? String ?: "no_descargado",
        creadoEn = toEpochMillis(data["creadoEn"]),
        actualizadoEn = toEpochMillis(data["actualizadoEn"])
    )

    fun itineraryToFirestoreMap(itinerary: Itinerary): Map<String, Any?> = mapOf(
        "userId" to itinerary.userId,
        "routeId" to itinerary.routeId,
        "titulo" to itinerary.titulo,
        "descripcion" to itinerary.descripcion,
        "municipioId" to itinerary.municipioId,
        "fecha" to Timestamp(Date(itinerary.fecha.takeIf { it > 0L } ?: System.currentTimeMillis())),
        "dias" to itinerary.dias,
        "presupuesto" to itinerary.presupuesto,
        "intereses" to itinerary.intereses.take(10),
        "paradas" to itinerary.paradas.take(40).map(::stopToMap),
        "costoTotal" to itinerary.costoTotal,
        "duracionTotalMin" to itinerary.duracionTotalMin,
        "origen" to itinerary.origen,
        "offlinePackStatus" to itinerary.offlinePackStatus,
        "creadoEn" to FieldValue.serverTimestamp(),
        "actualizadoEn" to FieldValue.serverTimestamp()
    )

    fun matchesCatalogFilters(poi: Poi, filters: CatalogFilters): Boolean {
        if (!poi.publicado) return false
        if (!filters.municipioId.isNullOrBlank() && poi.municipioId != filters.municipioId) return false
        if (!filters.categoriaId.isNullOrBlank() && poi.categoriaId != filters.categoriaId) return false
        if (filters.maxCosto != null && poi.costo > filters.maxCosto) return false
        val query = filters.texto.trim().lowercase()
        if (query.isNotEmpty()) {
            val matchesText = poi.nombre.lowercase().contains(query) ||
                    poi.descripcion.lowercase().contains(query) ||
                    poi.direccion.lowercase().contains(query)
            if (!matchesText) return false
        }
        return true
    }
}