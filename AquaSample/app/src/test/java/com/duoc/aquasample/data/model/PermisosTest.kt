package com.duoc.aquasample.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermisosTest {

    @Test
    fun `el operador registra y el supervisor valida`() {
        assertTrue(Permisos.puedeRegistrarMuestras(Rol.OPERADOR))
        assertFalse(Permisos.puedeCambiarEstado(Rol.OPERADOR))
        assertTrue(Permisos.puedeCambiarEstado(Rol.SUPERVISOR))
        assertFalse(Permisos.puedeRegistrarMuestras(Rol.SUPERVISOR))
    }

    @Test
    fun `el supervisor corrige y ve a todos los operadores, pero no exporta ni administra`() {
        assertTrue(Permisos.puedeEditar(Rol.SUPERVISOR, EstadoRevision.OBSERVADO))
        assertFalse(Permisos.puedeEditar(Rol.SUPERVISOR, EstadoRevision.VALIDADO))
        assertTrue(Permisos.veTodosLosOperadores(Rol.SUPERVISOR))
        assertFalse(Permisos.veSoloValidadas(Rol.SUPERVISOR))
        assertFalse(Permisos.puedeExportarReporte(Rol.SUPERVISOR))
        assertFalse(Permisos.puedeAdministrarUsuarios(Rol.SUPERVISOR))
        assertFalse(Permisos.puedeEliminarMuestras(Rol.SUPERVISOR))
    }

    @Test
    fun `el analista solo consulta`() {
        assertFalse(Permisos.puedeRegistrarMuestras(Rol.ANALISTA))
        assertFalse(Permisos.puedeCambiarEstado(Rol.ANALISTA))
    }

    @Test
    fun `sin sesion no se permite nada`() {
        assertFalse(Permisos.puedeRegistrarMuestras(null))
        assertFalse(Permisos.puedeCambiarEstado(null))
    }

    @Test
    fun `el operador edita solo si no esta validada`() {
        assertTrue(Permisos.puedeEditar(Rol.OPERADOR, EstadoRevision.PENDIENTE))
        assertTrue(Permisos.puedeEditar(Rol.OPERADOR, EstadoRevision.OBSERVADO))
        assertFalse(Permisos.puedeEditar(Rol.OPERADOR, EstadoRevision.VALIDADO))
        assertFalse(Permisos.puedeEditar(Rol.ANALISTA, EstadoRevision.PENDIENTE))
        assertFalse(Permisos.puedeEditar(null, EstadoRevision.PENDIENTE))
    }

    @Test
    fun `el analista ve solo validadas`() {
        assertTrue(Permisos.veSoloValidadas(Rol.ANALISTA))
        assertFalse(Permisos.veSoloValidadas(Rol.OPERADOR))
        assertFalse(Permisos.veSoloValidadas(null))
    }

    @Test
    fun `el administrador gestiona usuarios y ve el trabajo de todos`() {
        assertTrue(Permisos.puedeAdministrarUsuarios(Rol.ADMINISTRADOR))
        assertTrue(Permisos.veTodosLosOperadores(Rol.ADMINISTRADOR))
        assertTrue(Permisos.puedeExportarReporte(Rol.ADMINISTRADOR))
        assertFalse(Permisos.puedeRegistrarMuestras(Rol.ADMINISTRADOR))
        assertFalse(Permisos.puedeCambiarEstado(Rol.ADMINISTRADOR))
        assertFalse(Permisos.veSoloValidadas(Rol.ADMINISTRADOR))
    }

    @Test
    fun `solo el administrador gestiona usuarios`() {
        assertFalse(Permisos.puedeAdministrarUsuarios(Rol.OPERADOR))
        assertFalse(Permisos.puedeAdministrarUsuarios(Rol.ANALISTA))
        assertFalse(Permisos.puedeAdministrarUsuarios(null))
    }

    @Test
    fun `el analista exporta reportes y el operador no`() {
        assertTrue(Permisos.puedeExportarReporte(Rol.ANALISTA))
        assertTrue(Permisos.veTodosLosOperadores(Rol.ANALISTA))
        assertFalse(Permisos.puedeExportarReporte(Rol.OPERADOR))
        assertFalse(Permisos.veTodosLosOperadores(Rol.OPERADOR))
    }

    @Test
    fun `solo el administrador elimina muestras`() {
        assertTrue(Permisos.puedeEliminarMuestras(Rol.ADMINISTRADOR))
        assertFalse(Permisos.puedeEliminarMuestras(Rol.OPERADOR))
        assertFalse(Permisos.puedeEliminarMuestras(Rol.ANALISTA))
        assertFalse(Permisos.puedeEliminarMuestras(null))
    }
}
