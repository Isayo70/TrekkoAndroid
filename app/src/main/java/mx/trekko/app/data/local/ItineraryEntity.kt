package mx.trekko.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import mx.trekko.app.data.model.Itinerary
import mx.trekko.app.data.model.ItineraryStop
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "itineraries")
data class ItineraryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val routeId: String?,
    val titulo: String,
    val descripcion: String,
    val municipioId: String,
    val fecha: Long,
    val dias: Int,
    val presupuesto: Double,
    val interesesJson: String,
    val paradasJson: String,
    val costoTotal: Double,
    val duracionTotalMin: Int,
    val origen: String,
    val offlinePackStatus: String,
    val creadoEn: Long,
    val actualizadoEn: Long
)

fun Itinerary.toEntity(): ItineraryEntity {
    val interesesArr = JSONArray().apply {
        intereses.forEach { put(it) }
    }
    val paradasArr = JSONArray().apply {
        paradas.forEach { stop ->
            put(
                JSONObject().apply {
                    put("poiId", stop.poiId)
                    put("dia", stop.dia)
                    put("orden", stop.orden)
                    put("horaInicio", stop.horaInicio)
                    put("duracionMin", stop.duracionMin)
                    put("costo", stop.costo)
                    put("poiNombre", stop.poiNombre)
                    put("poiDescripcion", stop.poiDescripcion)
                    put("poiFoto", stop.poiFoto)
                    put("latitud", stop.latitud)
                    put("longitud", stop.longitud)
                    put("nota", stop.nota)
                }
            )
        }
    }
    return ItineraryEntity(
        id = id,
        userId = userId,
        routeId = routeId,
        titulo = titulo,
        descripcion = descripcion,
        municipioId = municipioId,
        fecha = fecha,
        dias = dias,
        presupuesto = presupuesto,
        interesesJson = interesesArr.toString(),
        paradasJson = paradasArr.toString(),
        costoTotal = costoTotal,
        duracionTotalMin = duracionTotalMin,
        origen = origen,
        offlinePackStatus = "descargado",
        creadoEn = creadoEn,
        actualizadoEn = actualizadoEn
    )
}

fun ItineraryEntity.toModel(): Itinerary {
    val interesesList = buildList {
        val arr = JSONArray(interesesJson)
        for (i in 0 until arr.length()) add(arr.getString(i))
    }
    val paradasList = buildList {
        val arr = JSONArray(paradasJson)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            add(
                ItineraryStop(
                    poiId = obj.optString("poiId"),
                    dia = obj.optInt("dia", 1),
                    orden = obj.optInt("orden", i + 1),
                    horaInicio = obj.optString("horaInicio", "09:00"),
                    duracionMin = obj.optInt("duracionMin", 60),
                    costo = obj.optDouble("costo", 0.0),
                    poiNombre = obj.optString("poiNombre"),
                    poiDescripcion = obj.optString("poiDescripcion"),
                    poiFoto = obj.optString("poiFoto"),
                    latitud = obj.optDouble("latitud", 0.0),
                    longitud = obj.optDouble("longitud", 0.0),
                    nota = obj.optString("nota")
                )
            )
        }
    }
    return Itinerary(
        id = id,
        userId = userId,
        routeId = routeId,
        titulo = titulo,
        descripcion = descripcion,
        municipioId = municipioId,
        fecha = fecha,
        dias = dias,
        presupuesto = presupuesto,
        intereses = interesesList,
        paradas = paradasList,
        costoTotal = costoTotal,
        duracionTotalMin = duracionTotalMin,
        origen = origen,
        offlinePackStatus = offlinePackStatus,
        creadoEn = creadoEn,
        actualizadoEn = actualizadoEn
    )
}