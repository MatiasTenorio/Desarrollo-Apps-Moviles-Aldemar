package com.duoc.aquasample.data.repository

import com.duoc.aquasample.data.model.Rol
import com.duoc.aquasample.data.model.Usuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SesionRepositoryTest {

    /** Almacén en memoria: simula las SharedPreferences del teléfono. */
    private class AlmacenEnMemoria(var guardado: Usuario? = null) : AlmacenSesion {
        override fun leer() = guardado
        override fun guardar(usuario: Usuario) {
            guardado = usuario
        }
        override fun borrar() {
            guardado = null
        }
    }

    private val ana = Usuario("Ana", "", Rol.OPERADOR, "ana@test.cl", token = "tok")

    @Test
    fun `la sesion guardada se recupera al abrir la app`() {
        val sesion = SesionRepository(AlmacenEnMemoria(guardado = ana))

        assertEquals(ana, sesion.usuario.value)
        assertEquals("tok", sesion.token)
    }

    @Test
    fun `iniciar guarda y cerrar borra`() {
        val almacen = AlmacenEnMemoria()
        val sesion = SesionRepository(almacen)

        sesion.iniciar(ana)
        assertEquals(ana, almacen.guardado)

        sesion.cerrar()
        assertNull(almacen.guardado)
        assertNull(sesion.usuario.value)
        assertNull(sesion.token)
    }

    @Test
    fun `sin almacen funciona solo en memoria`() {
        val sesion = SesionRepository()
        assertNull(sesion.usuario.value)
        sesion.iniciar(ana)
        assertEquals("tok", sesion.token)
    }
}
