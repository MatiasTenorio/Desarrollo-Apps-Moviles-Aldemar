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

/** Paso 1: pedir el código al correo. Paso 2: código + contraseña nueva. */
data class RecuperarUiState(
    val correo: String = "",
    val codigoEnviado: Boolean = false,
    val codigo: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val errores: Map<CampoCuenta, String> = emptyMap(),
    val aviso: String? = null,
    val error: String? = null,
    val enviando: Boolean = false,
    val cambiada: Boolean = false
)

class RecuperarViewModel(private val cuentas: ServicioCuentas) : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperarUiState())
    val uiState: StateFlow<RecuperarUiState> = _uiState.asStateFlow()

    fun onCorreoChange(valor: String) = cambiar(CampoCuenta.CORREO) { copy(correo = valor) }
    fun onCodigoChange(valor: String) {
        if (valor.length <= 6 && valor.all { it.isDigit() }) cambiar(CampoCuenta.CODIGO) { copy(codigo = valor) }
    }
    fun onContrasenaChange(valor: String) = cambiar(CampoCuenta.CONTRASENA) { copy(contrasena = valor) }
    fun onConfirmacionChange(valor: String) = cambiar(CampoCuenta.CONFIRMACION) { copy(confirmacion = valor) }

    private fun cambiar(campo: CampoCuenta, cambio: RecuperarUiState.() -> RecuperarUiState) =
        _uiState.update { it.cambio().copy(errores = it.errores - campo, error = null) }

    fun enviarCodigo() {
        val estado = _uiState.value
        if (estado.enviando) return
        ValidadorCuenta.correo(estado.correo)?.let { error ->
            _uiState.update { it.copy(errores = mapOf(CampoCuenta.CORREO to error)) }
            return
        }
        _uiState.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            cuentas.enviarCodigo(estado.correo)
                .onSuccess { aviso -> _uiState.update { it.copy(enviando = false, codigoEnviado = true, aviso = aviso) } }
                .onFailure { e -> _uiState.update { it.copy(enviando = false, error = e.message) } }
        }
    }

    /** Vuelve al paso 1 por si el correo estaba mal escrito. */
    fun cambiarCorreo() = _uiState.update { RecuperarUiState(correo = it.correo) }

    fun restablecer() {
        val estado = _uiState.value
        if (estado.enviando || !estado.codigoEnviado) return
        val errores = buildMap {
            ValidadorCuenta.codigo(estado.codigo)?.let { put(CampoCuenta.CODIGO, it) }
            ValidadorCuenta.contrasena(estado.contrasena)?.let { put(CampoCuenta.CONTRASENA, it) }
            ValidadorCuenta.confirmacion(estado.contrasena, estado.confirmacion)?.let { put(CampoCuenta.CONFIRMACION, it) }
        }
        if (errores.isNotEmpty()) {
            _uiState.update { it.copy(errores = errores) }
            return
        }
        _uiState.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            cuentas.restablecer(estado.correo, estado.codigo, estado.contrasena)
                .onSuccess { aviso -> _uiState.update { it.copy(enviando = false, cambiada = true, aviso = aviso) } }
                .onFailure { e -> _uiState.update { it.copy(enviando = false, error = e.message) } }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { RecuperarViewModel(appContainer().servicioCuentas) }
        }
    }
}
