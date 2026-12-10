package com.duoc.aquasample.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class AvisoSinConexionTest {

    @Test
    fun `el texto cuenta las muestras pendientes`() {
        assertEquals("Sin conexión · los registros se guardan en el teléfono", textoSinConexion(0))
        assertEquals("Sin conexión · 1 muestra pendiente de sincronizar", textoSinConexion(1))
        assertEquals("Sin conexión · 3 muestras pendientes de sincronizar", textoSinConexion(3))
    }
}
