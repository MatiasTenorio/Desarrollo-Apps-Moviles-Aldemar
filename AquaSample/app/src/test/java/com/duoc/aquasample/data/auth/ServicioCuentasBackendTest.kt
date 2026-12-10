package com.duoc.aquasample.data.auth

import com.duoc.aquasample.data.remote.AquaSampleApi
import com.duoc.aquasample.data.remote.CrearCuentaRequest
import com.duoc.aquasample.data.remote.CrearCuentaResponse
import com.duoc.aquasample.data.remote.RecuperarRequest
import com.duoc.aquasample.data.remote.RestablecerRequest
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ServicioCuentasBackendTest {

    private val api = mockk<AquaSampleApi>()
    private val servicio = ServicioCuentasBackend(api)

    private fun <T> error(codigo: Int, texto: String) = Response.error<T>(codigo, texto.toResponseBody(null))

    @Test
    fun `crear cuenta normaliza el correo y entrega el mensaje`() = runTest {
        coEvery { api.crearCuenta(CrearCuentaRequest("Ana", "ana@test.cl", "clave123")) } returns
            Response.success(CrearCuentaResponse("Cuenta creada", true))

        val creada = servicio.crear(" Ana ", " Ana@Test.cl ", "clave123").getOrThrow()

        assertEquals("Cuenta creada", creada.mensaje)
        assertTrue(creada.verificarCorreo)
    }

    @Test
    fun `los errores muestran el texto del backend o uno por defecto`() = runTest {
        coEvery { api.crearCuenta(any()) } returns error(409, "Ya existe una cuenta con ese correo")
        assertEquals("Ya existe una cuenta con ese correo", servicio.crear("A", "a@test.cl", "clave123").exceptionOrNull()?.message)

        coEvery { api.crearCuenta(any()) } returns error(500, "")
        assertEquals("No se pudo crear la cuenta", servicio.crear("A", "a@test.cl", "clave123").exceptionOrNull()?.message)

        coEvery { api.crearCuenta(any()) } throws IOException("sin red")
        assertTrue(servicio.crear("A", "a@test.cl", "clave123").exceptionOrNull()?.message!!.startsWith("No se pudo conectar"))
    }

    @Test
    fun `enviar codigo`() = runTest {
        coEvery { api.enviarCodigoRecuperacion(RecuperarRequest("ana@test.cl")) } returns
            Response.success("Te llegará un código".toResponseBody(null))
        assertEquals("Te llegará un código", servicio.enviarCodigo("ANA@test.cl").getOrThrow())

        coEvery { api.enviarCodigoRecuperacion(any()) } returns Response.success("".toResponseBody(null))
        assertEquals("Revisa tu correo", servicio.enviarCodigo("ana@test.cl").getOrThrow())

        coEvery { api.enviarCodigoRecuperacion(any()) } returns error(503, "Sin Insforge")
        assertEquals("Sin Insforge", servicio.enviarCodigo("ana@test.cl").exceptionOrNull()?.message)
    }

    @Test
    fun restablecer() = runTest {
        coEvery { api.restablecerContrasena(RestablecerRequest("ana@test.cl", "123456", "nueva123")) } returns
            Response.success("Contraseña actualizada.".toResponseBody(null))
        assertEquals("Contraseña actualizada.", servicio.restablecer("ana@test.cl", " 123456 ", "nueva123").getOrThrow())

        coEvery { api.restablecerContrasena(any()) } returns error(400, "El código no es válido o ya venció")
        assertEquals(
            "El código no es válido o ya venció",
            servicio.restablecer("ana@test.cl", "000000", "nueva123").exceptionOrNull()?.message
        )

        coEvery { api.restablecerContrasena(any()) } returns Response.success(null)
        assertEquals("Contraseña actualizada", servicio.restablecer("ana@test.cl", "123456", "nueva123").getOrThrow())
    }
}
