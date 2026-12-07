package mx.trekko.app.feature.catalog

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder
import mx.trekko.app.common.Formatters
import mx.trekko.app.data.model.Poi

object PoiContactHelper {

    fun sanitizePhoneDigits(raw: String): String =
        raw.filter { it.isDigit() }

    fun buildPhoneUri(telefono: String): String? {
        val digits = sanitizePhoneDigits(telefono)
        if (digits.length < 10) return null
        return "tel:$digits"
    }

    fun buildWhatsAppUri(whatsapp: String, poiName: String): String? {
        val digits = sanitizePhoneDigits(whatsapp)
        if (digits.length !in 10..15) return null
        val normalized = if (digits.length == 10) "52$digits" else digits
        val message = "Hola, vi $poiName en Trekko y me gustaría pedir informes."
        val encoded = URLEncoder.encode(message, Charsets.UTF_8.name()).replace("+", "%20")
        return "https://wa.me/$normalized?text=$encoded"
    }

    fun buildGeoUri(latitud: Double, longitud: Double, label: String): String {
        val encodedLabel = URLEncoder.encode(label, Charsets.UTF_8.name()).replace("+", "%20")
        return "geo:$latitud,$longitud?q=$latitud,$longitud($encodedLabel)"
    }

    fun formatPoiCost(costo: Double, unidadCosto: String): String {
        if (costo <= 0.0 || unidadCosto.equals("Gratis", ignoreCase = true)) {
            return "Gratis"
        }
        val formatted = Formatters.money(costo)
        return if (unidadCosto.isBlank()) formatted else "$formatted $unidadCosto"
    }

    fun formatPoiDuration(poi: Poi): String = when {
        poi.categoriaId == "hospedaje" || poi.duracionEstimadaMin <= 0 -> "Estancia libre"
        else -> Formatters.duration(poi.duracionEstimadaMin)
    }

    fun buildShareText(poi: Poi, municipalityName: String): String = buildString {
        appendLine("${poi.nombre} — $municipalityName")
        appendLine(poi.descripcion)
        appendLine("Horario: ${poi.horario}")
        appendLine("Costo: ${formatPoiCost(poi.costo, poi.unidadCosto)}")
        append("Ubicación: ${poi.direccion}")
    }

    fun openDialer(context: Context, telefono: String): Boolean {
        val uriString = buildPhoneUri(telefono) ?: return false
        return launchIntent(context, Intent(Intent.ACTION_DIAL, Uri.parse(uriString)))
    }

    fun openWhatsApp(context: Context, whatsapp: String, poiName: String): Boolean {
        val uriString = buildWhatsAppUri(whatsapp, poiName) ?: return false
        return launchIntent(context, Intent(Intent.ACTION_VIEW, Uri.parse(uriString)))
    }

    fun openInMaps(context: Context, poi: Poi): Boolean {
        val geoUri = buildGeoUri(poi.latitud, poi.longitud, poi.nombre)
        val launchedGeo = launchIntent(context, Intent(Intent.ACTION_VIEW, Uri.parse(geoUri)))
        if (launchedGeo) return true

        val webMaps = "https://www.google.com/maps/search/?api=1&query=${poi.latitud},${poi.longitud}"
        return launchIntent(context, Intent(Intent.ACTION_VIEW, Uri.parse(webMaps)))
    }

    fun sharePoi(context: Context, poi: Poi, municipalityName: String): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, poi.nombre)
            putExtra(Intent.EXTRA_TEXT, buildShareText(poi, municipalityName))
        }
        return launchIntent(context, Intent.createChooser(sendIntent, "Compartir lugar"))
    }

    private fun launchIntent(context: Context, intent: Intent): Boolean =
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
}