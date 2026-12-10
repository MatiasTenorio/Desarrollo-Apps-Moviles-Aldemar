package com.duoc.aquasample.data.model

import java.time.LocalDateTime

/** Campos del formulario de muestra que pueden tener un error propio. */
enum class CampoMuestra { CENTRO, TREN, LINEA, FECHA, TRAMO, CANTIDAD, FOTO, OBSERVACIONES }

/**
 * Reglas de negocio de una muestra, como funciones puras (sin Android ni UI):
 * reciben una muestra y devuelven sus errores. La pantalla solo decide dónde
 * mostrar cada mensaje (debajo de su campo); las reglas viven aquí.
 */
object ValidadorMuestra {

    const val MAX_OBSERVACIONES = 500
    const val MAX_TRAMO_CM = 100_000.0
    const val MAX_CANTIDAD = 9_999

    /** Un error por campo (el primero que falle), para mostrarlo bajo ese campo. */
    fun erroresPorCampo(muestra: Muestra, ahora: LocalDateTime = LocalDateTime.now()): Map<CampoMuestra, String> =
        buildMap {
            if (muestra.centro.isBlank()) put(CampoMuestra.CENTRO, "Selecciona el centro de cultivo")
            if (muestra.tren.isBlank()) put(CampoMuestra.TREN, "Selecciona el tren")
            if (muestra.linea <= 0) put(CampoMuestra.LINEA, "Selecciona una línea válida")
            // Margen de 5 minutos por diferencias de reloj entre teléfonos.
            if (muestra.fechaHora.isAfter(ahora.plusMinutes(5))) put(CampoMuestra.FECHA, "La fecha no puede ser futura")
            when {
                muestra.longitudTramoCm <= 0.0 -> put(CampoMuestra.TRAMO, "La longitud del tramo debe ser mayor a 0")
                muestra.longitudTramoCm > MAX_TRAMO_CM -> put(CampoMuestra.TRAMO, "El tramo no puede superar 100.000 cm")
            }
            val manual = muestra.cantidadManual
            when {
                manual != null && manual !in 0..MAX_CANTIDAD ->
                    put(CampoMuestra.CANTIDAD, "La cantidad debe estar entre 0 y $MAX_CANTIDAD")
                muestra.estado == EstadoRevision.VALIDADO && muestra.cantidadChoritos == 0 ->
                    put(CampoMuestra.CANTIDAD, "No se puede validar una muestra sin choritos contados")
            }
            // Decisión del equipo: una muestra lleva exactamente una foto.
            if (muestra.fotoPath.isNullOrBlank()) put(CampoMuestra.FOTO, "Agrega la foto de la muestra")
            if (muestra.observaciones.length > MAX_OBSERVACIONES) {
                put(CampoMuestra.OBSERVACIONES, "Las observaciones no pueden superar $MAX_OBSERVACIONES caracteres")
            }
        }

    /** Todos los errores en una lista (los de campo y los de las marcas). Vacía = válida. */
    fun validar(muestra: Muestra, ahora: LocalDateTime = LocalDateTime.now()): List<String> = buildList {
        addAll(erroresPorCampo(muestra, ahora).values)
        if (muestra.operador.isBlank()) add("Falta el operador")

        muestra.choritos
            .firstOrNull { chorito -> chorito.tamanoCm?.let { it <= 0.0 } == true }
            ?.let { add("El tamaño del chorito N° ${it.numero} debe ser mayor a 0") }

        muestra.choritos
            .firstOrNull { !marcaDentroDeLaFoto(it.posX) || !marcaDentroDeLaFoto(it.posY) }
            ?.let { add("La marca del chorito N° ${it.numero} está fuera de la foto") }

        if (muestra.choritos.map { it.numero }.toSet().size != muestra.choritos.size) {
            add("Hay choritos con el número repetido")
        }
    }

    fun esValida(muestra: Muestra): Boolean = validar(muestra).isEmpty()

    private fun marcaDentroDeLaFoto(valor: Float?): Boolean =
        valor == null || valor in 0f..1f
}
