package com.duoc.aquasample.data.repository

import com.duoc.aquasample.data.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Dónde se guarda la sesión entre aperturas de la app (SharedPreferences en el teléfono). */
interface AlmacenSesion {
    fun leer(): Usuario?
    fun guardar(usuario: Usuario)
    fun borrar()
}

/**
 * Usuario con sesión iniciada. Si hay almacén, la sesión sobrevive al cerrar
 * la app: el operador en terreno no necesita red para volver a entrar.
 */
class SesionRepository(private val almacen: AlmacenSesion? = null) {

    private val _usuario = MutableStateFlow(almacen?.leer())
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    val token: String?
        get() = _usuario.value?.token

    fun iniciar(usuario: Usuario) {
        almacen?.guardar(usuario)
        _usuario.value = usuario
    }

    fun cerrar() {
        almacen?.borrar()
        _usuario.value = null
    }
}
