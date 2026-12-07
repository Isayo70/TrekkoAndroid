package mx.trekko.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import mx.trekko.app.data.model.Poi

@Entity(tableName = "pois_cache")
data class PoiCacheEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val categoriaId: String,
    val municipioId: String,
    val descripcion: String,
    val direccion: String,
    val latitud: Double,
    val longitud: Double,
    val horario: String,
    val costo: Double,
    val unidadCosto: String,
    val duracionEstimadaMin: Int,
    val telefono: String,
    val whatsapp: String,
    val calificacion: Double,
    val fotoPrincipal: String
)

fun Poi.toCacheEntity(): PoiCacheEntity = PoiCacheEntity(
    id = id,
    nombre = nombre,
    categoriaId = categoriaId,
    municipioId = municipioId,
    descripcion = descripcion,
    direccion = direccion,
    latitud = latitud,
    longitud = longitud,
    horario = horario,
    costo = costo,
    unidadCosto = unidadCosto,
    duracionEstimadaMin = duracionEstimadaMin,
    telefono = telefono,
    whatsapp = whatsapp,
    calificacion = calificacion,
    fotoPrincipal = fotos.firstOrNull().orEmpty()
)

fun PoiCacheEntity.toModel(): Poi = Poi(
    id = id,
    nombre = nombre,
    categoriaId = categoriaId,
    municipioId = municipioId,
    descripcion = descripcion,
    direccion = direccion,
    latitud = latitud,
    longitud = longitud,
    horario = horario,
    costo = costo,
    unidadCosto = unidadCosto,
    duracionEstimadaMin = duracionEstimadaMin,
    telefono = telefono,
    whatsapp = whatsapp,
    fotos = if (fotoPrincipal.isNotBlank()) listOf(fotoPrincipal) else emptyList(),
    calificacion = calificacion
)