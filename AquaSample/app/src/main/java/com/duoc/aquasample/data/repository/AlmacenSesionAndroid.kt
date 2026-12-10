package com.duoc.aquasample.data.repository

import android.content.Context
import com.duoc.aquasample.data.model.Rol
import com.duoc.aquasample.data.model.Usuario

/** Sesión en SharedPreferences privadas de la app (otras apps no pueden leerlas). */
class AlmacenSesionAndroid(context: Context) : AlmacenSesion {

    private val preferencias = context.applicationContext.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    override fun leer(): Usuario? {
        val token = preferencias.getString("token", null) ?: return null
        val correo = preferencias.getString("correo", null) ?: return null
        return Usuario(
            nombreUsuario = preferencias.getString("nombre", correo) ?: correo,
            contrasena = "",
            rol = Rol.entries.firstOrNull { it.name == preferencias.getString("rol", null) } ?: Rol.OPERADOR,
            correo = correo,
            token = token
        )
    }

    override fun guardar(usuario: Usuario) {
        preferencias.edit()
            .putString("token", usuario.token)
            .putString("correo", usuario.correo)
            .putString("nombre", usuario.nombreUsuario)
            .putString("rol", usuario.rol.name)
            .apply()
    }

    override fun borrar() {
        preferencias.edit().clear().apply()
    }
}
