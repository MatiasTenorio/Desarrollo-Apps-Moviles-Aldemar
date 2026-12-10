package com.duoc.aquasample.data.auth

import com.duoc.aquasample.data.remote.AquaSampleApi
import com.duoc.aquasample.data.remote.CrearCuentaRequest
import com.duoc.aquasample.data.remote.RecuperarRequest
import com.duoc.aquasample.data.remote.RestablecerRequest
import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.Response

/** El mensaje viene listo para mostrarse (texto del backend o uno por defecto). */
class ErrorCuenta(mensaje: String) : Exception(mensaje)

data class CuentaCreada(val mensaje: String, val verificarCorreo: Boolean)

/** Crear cuenta y recuperar contraseña. Interface para probar los ViewModel sin red. */
interface ServicioCuentas {
    suspend fun crear(nombre: String, correo: String, contrasena: String): Result<CuentaCreada>
    suspend fun enviarCodigo(correo: String): Result<String>
    suspend fun restablecer(correo: String, codigo: String, nueva: String): Result<String>
}

class ServicioCuentasBackend(private val api: AquaSampleApi) : ServicioCuentas {

    override suspend fun crear(nombre: String, correo: String, contrasena: String) = llamar {
        val respuesta = api.crearCuenta(CrearCuentaRequest(nombre.trim(), correo.trim().lowercase(), contrasena))
        val cuerpo = respuesta.body()
        if (respuesta.isSuccessful && cuerpo != null) CuentaCreada(cuerpo.mensaje, cuerpo.verificarCorreo)
        else throw ErrorCuenta(mensajeDe(respuesta, "No se pudo crear la cuenta"))
    }

    override suspend fun enviarCodigo(correo: String) = llamar {
        val respuesta = api.enviarCodigoRecuperacion(RecuperarRequest(correo.trim().lowercase()))
        if (respuesta.isSuccessful) respuesta.body()?.string()?.takeIf { it.isNotBlank() } ?: "Revisa tu correo"
        else throw ErrorCuenta(mensajeDe(respuesta, "No se pudo enviar el código"))
    }

    override suspend fun restablecer(correo: String, codigo: String, nueva: String) = llamar {
        val respuesta = api.restablecerContrasena(RestablecerRequest(correo.trim().lowercase(), codigo.trim(), nueva))
        if (respuesta.isSuccessful) respuesta.body()?.string()?.takeIf { it.isNotBlank() } ?: "Contraseña actualizada"
        else throw ErrorCuenta(mensajeDe(respuesta, "No se pudo cambiar la contraseña"))
    }

    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> = try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e
    } catch (e: ErrorCuenta) {
        Result.failure(e)
    } catch (e: IOException) {
        Result.failure(ErrorCuenta("No se pudo conectar con el servidor de AquaSample. Revisa tu conexión."))
    }

    /** El backend responde los errores en texto plano y en español. */
    private fun mensajeDe(respuesta: Response<*>, porDefecto: String): String =
        respuesta.errorBody()?.string()?.takeIf { it.isNotBlank() && it.length < 300 } ?: porDefecto
}
