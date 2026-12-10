package com.duoc.aquasample.ui.cuenta

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.aquasample.data.auth.ValidadorCuenta

@Composable
fun RegistroScreen(
    onVolver: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = RegistroViewModel.Factory)
) {
    val estado by viewModel.uiState.collectAsState()
    FormularioCuenta(titulo = "Crear cuenta", onVolver = onVolver) {
        val exito = estado.exito
        if (exito != null) {
            Text(exito, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("registro_exito"))
            Text(
                "Tu cuenta parte con el rol Operador. Si necesitas otro rol, pídeselo al Administrador.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) { Text("Ir a iniciar sesión") }
            return@FormularioCuenta
        }
        CampoTexto("Nombre y apellido", estado.nombre, viewModel::onNombreChange, estado.errores[CampoCuenta.NOMBRE], "registro_nombre")
        CampoTexto(
            "Correo", estado.correo, viewModel::onCorreoChange, estado.errores[CampoCuenta.CORREO], "registro_correo",
            teclado = KeyboardType.Email
        )
        CampoContrasena(
            "Contraseña", estado.contrasena, viewModel::onContrasenaChange,
            estado.errores[CampoCuenta.CONTRASENA] ?: "Mínimo ${ValidadorCuenta.MIN_CONTRASENA} caracteres",
            esError = CampoCuenta.CONTRASENA in estado.errores, tag = "registro_contrasena"
        )
        CampoContrasena(
            "Repite la contraseña", estado.confirmacion, viewModel::onConfirmacionChange,
            estado.errores[CampoCuenta.CONFIRMACION], esError = CampoCuenta.CONFIRMACION in estado.errores,
            tag = "registro_confirmacion"
        )
        estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("registro_error")) }
        BotonEnviar("Crear cuenta", estado.enviando, viewModel::crearCuenta, "boton_crear_cuenta")
    }
}

@Composable
fun RecuperarScreen(
    onVolver: () -> Unit,
    viewModel: RecuperarViewModel = viewModel(factory = RecuperarViewModel.Factory)
) {
    val estado by viewModel.uiState.collectAsState()
    FormularioCuenta(titulo = "Recuperar contraseña", onVolver = onVolver) {
        AnimatedContent(targetState = estado.cambiada to estado.codigoEnviado, label = "paso_recuperar") { (cambiada, enviado) ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    cambiada -> {
                        Text(estado.aviso.orEmpty(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("recuperar_exito"))
                        Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) { Text("Ir a iniciar sesión") }
                    }
                    !enviado -> {
                        Text("Te enviaremos un código de 6 dígitos al correo de tu cuenta.")
                        CampoTexto(
                            "Correo", estado.correo, viewModel::onCorreoChange, estado.errores[CampoCuenta.CORREO],
                            "recuperar_correo", teclado = KeyboardType.Email
                        )
                        estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        BotonEnviar("Enviar código", estado.enviando, viewModel::enviarCodigo, "boton_enviar_codigo")
                    }
                    else -> {
                        Text(estado.aviso.orEmpty())
                        Text("Correo: ${estado.correo.trim()}", fontWeight = FontWeight.SemiBold)
                        CampoTexto(
                            "Código", estado.codigo, viewModel::onCodigoChange, estado.errores[CampoCuenta.CODIGO],
                            "recuperar_codigo", teclado = KeyboardType.NumberPassword
                        )
                        CampoContrasena(
                            "Contraseña nueva", estado.contrasena, viewModel::onContrasenaChange,
                            estado.errores[CampoCuenta.CONTRASENA] ?: "Mínimo ${ValidadorCuenta.MIN_CONTRASENA} caracteres",
                            esError = CampoCuenta.CONTRASENA in estado.errores, tag = "recuperar_contrasena"
                        )
                        CampoContrasena(
                            "Repite la contraseña", estado.confirmacion, viewModel::onConfirmacionChange,
                            estado.errores[CampoCuenta.CONFIRMACION], esError = CampoCuenta.CONFIRMACION in estado.errores,
                            tag = "recuperar_confirmacion"
                        )
                        estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("recuperar_error")) }
                        BotonEnviar("Cambiar contraseña", estado.enviando, viewModel::restablecer, "boton_restablecer")
                        TextButton(onClick = viewModel::cambiarCorreo) { Text("Usar otro correo o reenviar código") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormularioCuenta(titulo: String, onVolver: () -> Unit, contenido: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) { contenido() }
    }
}

@Composable
private fun CampoTexto(
    etiqueta: String,
    valor: String,
    onCambio: (String) -> Unit,
    error: String?,
    tag: String,
    teclado: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { mensaje -> @Composable { Text(mensaje) } },
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    )
}

@Composable
private fun CampoContrasena(
    etiqueta: String,
    valor: String,
    onCambio: (String) -> Unit,
    ayuda: String?,
    esError: Boolean,
    tag: String
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        isError = esError,
        supportingText = ayuda?.let { mensaje -> @Composable { Text(mensaje) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    )
}

@Composable
private fun BotonEnviar(texto: String, enviando: Boolean, onClick: () -> Unit, tag: String) {
    Button(
        onClick = onClick,
        enabled = !enviando,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag(tag)
    ) {
        if (enviando) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        else Text(texto)
    }
}
