package com.duoc.aquasample.data.repository

import org.junit.Assert.assertTrue
import org.junit.Test

class AvisoReferencialTest {

    private fun condiciones(centro: String, hora: String?) =
        CondicionesMarinas(centro, hora, 0.5, 6.0, 11.0, 1.0)

    @Test
    fun `aclara que es una estimacion e incluye punto y hora`() {
        val aviso = avisoReferencial(condiciones("Centro Bahía Norte", "2026-11-24T09:00"))

        assertTrue(aviso.startsWith("Estimación referencial del modelo Open-Meteo Marine, no es una medición del centro."))
        assertTrue(aviso.contains("41,72° S, 73,10° O"))
        assertTrue(aviso.contains("Dato de 24/11/2026 09:00"))
    }

    @Test
    fun `sin coordenadas ni hora valida igual muestra el aviso`() {
        val aviso = avisoReferencial(condiciones("Centro desconocido", "no-es-fecha"))

        assertTrue(aviso.contains("punto aproximado"))
        assertTrue(!aviso.contains("Dato de"))
    }
}
