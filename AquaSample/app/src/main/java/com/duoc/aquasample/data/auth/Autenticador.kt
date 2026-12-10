package com.duoc.aquasample.data.auth

import com.duoc.aquasample.data.model.Rol
import com.duoc.aquasample.data.model.Usuario
import com.duoc.aquasample.data.remote.AquaSampleApi
import com.duoc.aquasample.data.remote.LoginRequest
import com.duoc.aquasample.data.remote.LoginResponse
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Por qué no se pudo iniciar sesión; la pantalla muestra un mensaje distinto para cada caso. */
sealed class ErrorLogin(mensaje: String) : Exception(mensaje) {
    class CredencialesInvalidas : ErrorLogin("Correo o contraseña incorrectos")
    class SinConexion : ErrorLogin("No se pudo conectar con el servidor de AquaSample. Revisa tu conexión.")
    class ServicioNoDisponible : ErrorLogin("No se pudo verificar tu cuenta. Intenta de nuevo en unos minutos.")
    class CorreoSinVerificar : ErrorLogin("Primero confirma tu correo: abre el mensaje de verificación que te llegó.")
}

/** Inicia sesión y entrega el usuario con su rol y token. Interface para poder probar el Login sin red. */
fun interface Autenticador {
    suspend fun iniciarSesion(correo: String, contrasena: String): Result<Usuario>
}

/**
 * El backend verifica la contraseña con Insforge (las contraseñas viven solo
 * ahí) y entrega su propio token, que la app envía en cada petición. Sin
 * backend no hay login: es quien decide el rol, así que la app no puede suponerlo.
 */
class AutenticadorBackend(private val api: AquaSampleApi) : Autenticador {

    override suspend fun iniciarSesion(correo: String, contrasena: String): Result<Usuario> {
        val respuesta = try {
            api.iniciarSesion(LoginRequest(correo.trim().lowercase(), contrasena))
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            return Result.failure(ErrorLogin.SinConexion())
        }
        val cuerpo = respuesta.body()
        return when {
            respuesta.isSuccessful && cuerpo != null -> Result.success(cuerpo.aUsuario())
            respuesta.code() == 403 -> Result.failure(ErrorLogin.CorreoSinVerificar())
            respuesta.code() in 400..499 -> Result.failure(ErrorLogin.CredencialesInvalidas())
            else -> Result.failure(ErrorLogin.ServicioNoDisponible())
        }
    }
}

internal fun LoginResponse.aUsuario(): Usuario = Usuario(
    nombreUsuario = nombre,
    contrasena = "",
    rol = Rol.entries.firstOrNull { it.name == rol } ?: Rol.OPERADOR,
    correo = correo,
    token = token
)
