package com.music.bitchord.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * The audio panel's findings in the listener's language.
 *
 * What the fidelity score and the output path report — grades, routes, reasons — are fixed
 * English phrases the playback layer also compares and logs, so they are put into words here,
 * at the last moment, rather than translated where they are made. Anything not known, a
 * device's or a codec's name among them, is shown as it came.
 */
@Composable
@ReadOnlyComposable
internal fun audioText(text: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return if (locale?.language == "es") audioTextSpanish(text) else text
}

internal fun audioTextSpanish(text: String): String {
    SPANISH[text]?.let { return it }
    for ((from, to) in SPANISH_PREFIXES) {
        if (text.startsWith(from)) return to + text.removePrefix(from)
    }
    return text
}

private val SPANISH = mapOf(
    "Fidelity" to "Fidelidad",
    "Bit-Perfect" to "Bit a bit",
    "Direct Output" to "Salida directa",
    "Original Quality" to "Calidad original",
    "Checking Output" to "Revisando la salida",
    "Reference" to "Referencia",
    "High fidelity" to "Alta fidelidad",
    "Mixed path" to "Ruta mixta",
    "Processed" to "Procesado",
    "Heavily processed" to "Muy procesado",
    "PCM Data Rate" to "Datos PCM",
    "The phone's speaker plays 16 bits. With headphones you hear the full quality." to
        "La bocina del teléfono suena a 16 bits. Con audífonos escuchas la calidad completa.",
    "Loudness normalization" to "Volumen parejo",
    "Equalizer" to "Ecualizador",
    "Spatial audio" to "Audio espacial",
    "Vocal cut" to "Voz reducida",
    "Simulated Dolby Atmos" to "Dolby Atmos simulado",
    "Speed & Pitch" to "Velocidad y tono",
    "DSD converted to PCM" to "DSD convertido a PCM",
    "Output cannot preserve decoded PCM precision" to "La salida usa menos precisión que la canción",
    "Modified" to "Modificado",
    "Direct USB" to "USB directo",
    "Native DSD" to "DSD nativo",
    "USB DoP" to "DoP por USB",
    "Android 14+ USB" to "USB de Android 14+",
    "AAudio Exclusive" to "AAudio exclusivo",
    "Direct PCM" to "PCM directo",
    "USB Audio" to "Audio USB",
    "Wired Hi-Res" to "Hi-Res por cable",
    "HDMI Hi-Res" to "Hi-Res por HDMI",
    "Converted" to "Convertido",
    "Standard Output" to "Salida estándar",
    "Handled by Android" to "A cargo de Android",
    "Direct USB unavailable · Handled by Android" to "USB directo no disponible · A cargo de Android",
    "Matching DAC output…" to "Ajustando la salida del DAC…",
    "DSD converted to PCM because USB software volume is on" to
        "DSD convertido a PCM porque el volumen USB por software está activo",
    "DAC required format conversion" to "El DAC necesitó convertir el formato",
    "Transport reports altered PCM samples" to "La salida indica muestras PCM alteradas",
    "DAC output precision is narrower than decoded PCM" to "El DAC usa menos precisión que el PCM decodificado",
    "PCM precision reduced during playback" to "Se redujo la precisión PCM al reproducir",
    "Bluetooth re-encodes PCM" to "Bluetooth vuelve a codificar el audio",
    "None" to "Ninguno",
    "Passthrough" to "Sin cambios",
    "Resampled" to "Remuestreado",
    "Resampler" to "Remuestreador",
    "Bypassed" to "Omitido",
    "Processing" to "Procesamiento",
    "DSD to PCM" to "DSD a PCM",
    "Route" to "Ruta",
    "Wired" to "Cable",
    "Phone Speaker" to "Bocina del teléfono",
    "Audio Output" to "Salida de audio",
    "System default" to "Predeterminado del sistema",
    "Transport" to "Transporte",
    "Dedicated output" to "Salida dedicada",
    "USB volume" to "Volumen USB",
    "DAC hardware" to "Control del DAC",
    "Fixed" to "Fijo",
    "Source DSD" to "DSD de origen",
    "Active DAC output" to "Salida activa del DAC",
    "Decoded PCM" to "PCM decodificado",
    "USB Protocol" to "Protocolo USB",
    "Clock & Pacing" to "Reloj y ritmo",
    "Lost Frames" to "Cuadros perdidos",
    "Changes" to "Cambios",
    "PCM samples changed in the USB output path" to "Las muestras PCM cambiaron en la salida USB",
    "PCM samples changed in the output path" to "Las muestras PCM cambiaron en la salida",
    "USB Device Capability" to "Capacidad del dispositivo USB",
    "Codec" to "Códec",
    "System Managed" to "A cargo del sistema",
    "Codec Bits" to "Bits del códec",
    "Codec Sample Rate" to "Frecuencia del códec",
    "Codec Bitrate" to "Tasa de bits del códec",
    "Codec Mode" to "Modo del códec",
    "Output precision" to "Precisión de salida",
    "32-bit float requested · 16-bit PCM active" to "Se pidió flotante de 32 bits · PCM de 16 bits activo",
    "Bit-exact to DAC" to "Exacto hasta el DAC",
    "Bit-exact to AudioTrack" to "Exacto hasta AudioTrack",
    "MQA Original" to "MQA original",
    "Reported by Android for the connected USB device. This describes device capabilities and may differ from the active playback format." to
        "Lo indica Android para el dispositivo USB conectado. Describe lo que puede hacer y puede no coincidir con el formato en uso.",
)

private val SPANISH_PREFIXES = listOf(
    "Resampled " to "Remuestreado ",
    "Reduced " to "Reducido ",
    "USB frames lost " to "Cuadros USB perdidos ",
    "Software (" to "Software (",
)
