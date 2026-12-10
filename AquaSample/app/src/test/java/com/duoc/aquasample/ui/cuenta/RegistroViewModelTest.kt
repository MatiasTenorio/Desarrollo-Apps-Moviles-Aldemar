package com.duoc.aquasample.ui.cuenta

import com.duoc.aquasample.data.auth.CuentaCreada
import com.duoc.aquasample.data.auth.ErrorCuenta
import com.duoc.aquasample.data.auth.ServicioCuentas
import com.duoc.aquasample.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class RegistroViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cuentas = mockk<ServicioCuentas>()
    private val viewModel = RegistroViewModel(cuentas)

    private fun completar(confirmacion: String = "clave123") {
        viewModel.onNombreChange("Ana")
        viewModel.onCorreoChange("ana@test.cl")
        viewModel.onContrasenaChange("clave123")
        viewModel.onConfirmacionChange(confirmacion)
    }

    @Test
    fun `un formulario vacio marca cada campo sin llamar al backend`() = runTest {
        viewModel.crearCuenta()

        // Confirmación vacía coincide con la contraseña vacía: su error lo cubre "Usa al menos 8 caracteres".
        assertEquals(
            setOf(CampoCuenta.NOMBRE, CampoCuenta.CORREO, CampoCuenta.CONTRASENA),
            viewModel.uiState.value.errores.keys
        )
        coVerify(exactly = 0) { cuentas.crear(any(), any(), any()) }

        viewModel.onNombreChange("Ana")
        assertNull(viewModel.uiState.value.errores[CampoCuenta.NOMBRE])
    }

    @Test
    fun `las contrasenas deben coincidir`() {
        completar(confirmacion = "otra1234")
        viewModel.crearCuenta()
        assertEquals("Las contraseñas no coinciden", viewModel.uiState.value.errores[CampoCuenta.CONFIRMACION])
    }

    @Test
    fun `cuenta creada muestra el mensaje y no se puede enviar dos veces`() = runTest {
        coEvery { cuentas.crear("Ana", "ana@test.cl", "clave123") } returns Result.success(CuentaCreada("Cuenta creada", false))
        completar()

        viewModel.crearCuenta()
        viewModel.crearCuenta()

        assertEquals("Cuenta creada", viewModel.uiState.value.exito)
        coVerify(exactly = 1) { cuentas.crear(any(), any(), any()) }
    }

    @Test
    fun `un error del backend se muestra`() = runTest {
        coEvery { cuentas.crear(any(), any(), any()) } returns Result.failure(ErrorCuenta("Ya existe una cuenta con ese correo"))
        completar()

        viewModel.crearCuenta()

        assertEquals("Ya existe una cuenta con ese correo", viewModel.uiState.value.error)
        viewModel.onCorreoChange("otra@test.cl")
        assertNull(viewModel.uiState.value.error)
    }
}
