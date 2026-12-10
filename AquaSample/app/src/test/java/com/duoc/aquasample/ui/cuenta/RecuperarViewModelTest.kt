package com.duoc.aquasample.ui.cuenta

import com.duoc.aquasample.data.auth.ErrorCuenta
import com.duoc.aquasample.data.auth.ServicioCuentas
import com.duoc.aquasample.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecuperarViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cuentas = mockk<ServicioCuentas>()
    private val viewModel = RecuperarViewModel(cuentas)

    private fun pasarAlPaso2() {
        coEvery { cuentas.enviarCodigo("ana@test.cl") } returns Result.success("Te llegará un código")
        viewModel.onCorreoChange("ana@test.cl")
        viewModel.enviarCodigo()
    }

    @Test
    fun `un correo invalido no pide el codigo`() = runTest {
        viewModel.onCorreoChange("ana")
        viewModel.enviarCodigo()

        assertEquals("El correo no es válido", viewModel.uiState.value.errores[CampoCuenta.CORREO])
        coVerify(exactly = 0) { cuentas.enviarCodigo(any()) }
    }

    @Test
    fun `enviar el codigo pasa al segundo paso`() = runTest {
        pasarAlPaso2()

        assertTrue(viewModel.uiState.value.codigoEnviado)
        assertEquals("Te llegará un código", viewModel.uiState.value.aviso)
    }

    @Test
    fun `si no se pudo enviar se queda en el primer paso`() = runTest {
        coEvery { cuentas.enviarCodigo(any()) } returns Result.failure(ErrorCuenta("Sin Insforge"))
        viewModel.onCorreoChange("ana@test.cl")
        viewModel.enviarCodigo()

        assertFalse(viewModel.uiState.value.codigoEnviado)
        assertEquals("Sin Insforge", viewModel.uiState.value.error)
    }

    @Test
    fun `el codigo solo acepta hasta 6 digitos`() {
        viewModel.onCodigoChange("12a")
        viewModel.onCodigoChange("1234567")
        assertEquals("", viewModel.uiState.value.codigo)
        viewModel.onCodigoChange("123456")
        assertEquals("123456", viewModel.uiState.value.codigo)
    }

    @Test
    fun `restablecer valida y cambia la contrasena`() = runTest {
        pasarAlPaso2()
        viewModel.restablecer()
        assertEquals(
            setOf(CampoCuenta.CODIGO, CampoCuenta.CONTRASENA),
            viewModel.uiState.value.errores.keys
        )

        coEvery { cuentas.restablecer("ana@test.cl", "123456", "nueva123") } returns Result.success("Contraseña actualizada")
        viewModel.onCodigoChange("123456")
        viewModel.onContrasenaChange("nueva123")
        viewModel.onConfirmacionChange("nueva123")
        viewModel.restablecer()

        assertTrue(viewModel.uiState.value.cambiada)
        assertEquals("Contraseña actualizada", viewModel.uiState.value.aviso)
    }

    @Test
    fun `un codigo vencido muestra el error y se puede volver a empezar`() = runTest {
        pasarAlPaso2()
        coEvery { cuentas.restablecer(any(), any(), any()) } returns Result.failure(ErrorCuenta("El código no es válido o ya venció"))
        viewModel.onCodigoChange("000000")
        viewModel.onContrasenaChange("nueva123")
        viewModel.onConfirmacionChange("nueva123")
        viewModel.restablecer()

        assertEquals("El código no es válido o ya venció", viewModel.uiState.value.error)

        viewModel.cambiarCorreo()
        assertFalse(viewModel.uiState.value.codigoEnviado)
        assertEquals("ana@test.cl", viewModel.uiState.value.correo)
    }

    @Test
    fun `restablecer sin haber pedido el codigo no hace nada`() = runTest {
        viewModel.restablecer()
        coVerify(exactly = 0) { cuentas.restablecer(any(), any(), any()) }
    }
}
