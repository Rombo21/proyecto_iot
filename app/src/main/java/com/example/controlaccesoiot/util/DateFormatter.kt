package com.example.controlaccesoiot.util

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Convierte fechas ISO-8601 UTC provenientes del servidor AWS a la zona horaria local del dispositivo.
 */
object DateFormatter {

    private val inputPatterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd HH:mm:ss"
    )

    fun formatFechaHora(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""

        for (pattern in inputPatterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val date = parser.parse(trimmed)
                if (date != null) {
                    val output = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).apply {
                        timeZone = TimeZone.getDefault()
                    }
                    return output.format(date)
                }
            } catch (_: Exception) {
                // Probar siguiente patrón
            }
        }
        return trimmed.replace("T", " ").replace("Z", "").substringBefore(".")
    }
}
