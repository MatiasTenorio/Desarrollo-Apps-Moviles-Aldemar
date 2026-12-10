package com.duoc.aquasample.data.remote

/** Lo que la app envía al backend tras iniciar sesión en Insforge. */
data class RegistroUsuarioRequest(
    val correo: String
)

/** Usuario guardado en la base propia (MySQL): nombre visible y rol. */
data class UsuarioRemotoResponse(
    val correo: String,
    val nombre: String,
    val rol: String,
    /** id en MySQL; lo usa la pantalla del Administrador para editar. */
    val id: Long = 0
)

/** Alta que hace el Administrador; la contraseña no viaja al backend, solo a Insforge. */
data class AltaUsuarioRequest(
    val correo: String,
    val nombre: String,
    val rol: String
)

data class LoginRequest(
    val correo: String,
    val contrasena: String
)

data class LoginResponse(
    val token: String,
    val correo: String,
    val nombre: String,
    val rol: String
)

data class ActualizarUsuarioRequest(
    val nombre: String,
    val rol: String
)

/** Crear cuenta desde la app (queda como Operador). */
data class CrearCuentaRequest(
    val nombre: String,
    val correo: String,
    val contrasena: String
)

data class CrearCuentaResponse(
    val mensaje: String,
    val verificarCorreo: Boolean
)

data class RecuperarRequest(val correo: String)

data class RestablecerRequest(
    val correo: String,
    val codigo: String,
    val contrasenaNueva: String
)
