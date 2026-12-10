package com.duoc.aquasample.ui.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.duoc.aquasample.data.auth.ServicioCuentas
import com.duoc.aquasample.data.auth.ValidadorCuenta
import com.duoc.aquasample.ui.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CampoCuenta { NOMBRE, CORREO, CONTRASENA, CONFIRMACION, CODIGO }

data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val errores: Map<CampoCuenta, String> = emptyMap(),
    val error: String? = null,
    val enviando: Boolean = false,
    /** Mensaje de éxito; si no es null la cuenta ya se creó. */
    val exito: String? = null
)

class RegistroViewModel(private val cuentas: ServicioCuentas) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    fun onNombreChange(valor: String) = cambiar(CampoCuenta.NOMBRE) { copy(nombre = valor) }
    fun onCorreoChange(valor: String) = cambiar(CampoCuenta.CORREO) { copy(correo = valor) }
    fun onContrasenaChange(valor: String) = cambiar(CampoCuenta.CONTRASENA) { copy(contrasena = valor) }
    fun onConfirmacionChange(valor: String) = cambiar(CampoCuenta.CONFIRMACION) { copy(confirmacion = valor) }

    private fun cambiar(campo: CampoCuenta, cambio: RegistroUiState.() -> RegistroUiState) =
        _uiState.update { it.cambio().copy(errores = it.errores - campo, error = null) }

    fun crearCuenta() {
        val estado = _uiState.value
        if (estado.enviando || estado.exito != null) return
        val errores = buildMap {
            ValidadorCuenta.nombre(estado.nombre)?.let { put(CampoCuenta.NOMBRE, it) }
            ValidadorCuenta.correo(estado.correo)?.let { put(CampoCuenta.CORREO, it) }
            ValidadorCuenta.contrasena(estado.contrasena)?.let { put(CampoCuenta.CONTRASENA, it) }
            ValidadorCuenta.confirmacion(estado.contrasena, estado.confirmacion)?.let { put(CampoCuenta.CONFIRMACION, it) }
        }
        if (errores.isNotEmpty()) {
            _uiState.update { it.copy(errores = errores) }
            return
        }
        _uiState.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            cuentas.crear(estado.nombre, estado.correo, estado.contrasena)
                .onSuccess { creada -> _uiState.update { it.copy(enviando = false, exito = creada.mensaje) } }
                .onFailure { e -> _uiState.update { it.copy(enviando = false, error = e.message ?: "No se pudo crear la cuenta") } }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { RegistroViewModel(appContainer().servicioCuentas) }
        }
    }
}
