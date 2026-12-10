package com.duoc.aquasample.data.auth

import com.duoc.aquasample.data.model.Rol
import com.duoc.aquasample.data.remote.AquaSampleApi
import com.duoc.aquasample.data.remote.LoginRequest
import com.duoc.aquasample.data.remote.LoginResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class AutenticadorBackendTest {

    private val api = mockk<AquaSampleApi>()
    private val autenticador = AutenticadorBackend(api)

    private fun error(codigo: Int) = Response.error<LoginResponse>(codigo, "".toResponseBody(null))

    @Test
    fun `login correcto entrega nombre, rol y token del backend`() = runTest {
        coEvery { api.iniciarSesion(LoginRequest("ana@test.cl", "clave123")) } returns
            Response.success(LoginResponse("tok", "ana@test.cl", "Ana", "ANALISTA"))

        val usuario = autenticador.iniciarSesion(" Ana@Test.cl ", "clave123").getOrThrow()

        assertEquals("Ana", usuario.nombreUsuario)
        assertEquals(Rol.ANALISTA, usuario.rol)
        assertEquals("ana@test.cl", usuario.correo)
        assertEquals("tok", usuario.token)
    }

    @Test
    fun `un rol desconocido queda como operador`() = runTest {
        coEvery { api.iniciarSesion(any()) } returns Response.success(LoginResponse("t", "a@test.cl", "A", "OTRO"))
        assertEquals(Rol.OPERADOR, autenticador.iniciarSesion("a@test.cl", "x").getOrThrow().rol)
    }

    @Test
    fun `cada respuesta del backend tiene su mensaje`() = runTest {
        coEvery { api.iniciarSesion(any()) } returns error(401)
        assertTrue(autenticador.iniciarSesion("a@test.cl", "x").exceptionOrNull() is ErrorLogin.CredencialesInvalidas)

        coEvery { api.iniciarSesion(any()) } returns error(403)
        assertTrue(autenticador.iniciarSesion("a@test.cl", "x").exceptionOrNull() is ErrorLogin.CorreoSinVerificar)

        coEvery { api.iniciarSesion(any()) } returns error(503)
        assertTrue(autenticador.iniciarSesion("a@test.cl", "x").exceptionOrNull() is ErrorLogin.ServicioNoDisponible)
    }

    @Test
    fun `sin red no inventa un rol`() = runTest {
        coEvery { api.iniciarSesion(any()) } throws IOException("sin red")

        val error = autenticador.iniciarSesion("a@test.cl", "x").exceptionOrNull()

        assertTrue(error is ErrorLogin.SinConexion)
        coVerify(exactly = 1) { api.iniciarSesion(any()) }
    }
}
