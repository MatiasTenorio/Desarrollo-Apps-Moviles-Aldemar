package com.duoc.aquasample.data.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** 950.0 → "950 cm"; 1250.5 → "1.250,5 cm" (formato chileno, sin ",0" sobrante). */
fun formatearCm(valor: Double): String {
    val formato = DecimalFormat("#,##0.#", DecimalFormatSymbols(Locale.forLanguageTag("es-CL")))
    return "${formato.format(valor)} cm"
}
