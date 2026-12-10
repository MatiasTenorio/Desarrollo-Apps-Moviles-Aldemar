package com.duoc.aquasample.ui.newSample

import java.time.format.DateTimeFormatter
import java.time.ZoneOffset
import java.time.LocalDate
import java.time.Instant
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePicker
import com.duoc.aquasample.data.model.Catalogos
import com.duoc.aquasample.data.model.CampoMuestra
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.filled.CalendarMonth
import com.duoc.aquasample.ui.components.Tinta
import androidx.compose.foundation.layout.imePadding
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.duoc.aquasample.ui.components.SampleWizardStepper
import com.duoc.aquasample.ui.components.SelectorDesplegable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import java.io.File
import com.duoc.aquasample.ui.theme.AldemarPrincipal

/**
 * Paso 1 del asistente "Nueva muestra": elegir línea y agregar la foto.
 * Solo se permite UNA foto por muestra: al capturarla, reemplaza el
 * placeholder (ícono + texto) dentro del mismo recuadro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSampleLineaFotosScreen(
    viewModel: NewSampleViewModel = viewModel(factory = NewSampleViewModel.Factory),
    onBack: () -> Unit = {},
    onSiguiente: () -> Unit = {},
    onAbrirCamara: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var mostrarSelectorFoto by remember { mutableStateOf(false) }
    var mostrarCalendario by remember { mutableStateOf(false) }
    val errores = uiState.erroresCampo

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onFotoSeleccionadaDesdeGaleria(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                title = { Text("Nueva muestra", fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                // El teclado empuja el contenido hacia arriba en vez de taparlo.
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            SampleWizardStepper(
                currentStep = 1,
                stepLabels = PASOS_ASISTENTE
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text("1. Identifica la línea", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            SelectorDesplegable(
                etiqueta = "Centro de cultivo",
                opciones = uiState.centros,
                seleccionada = uiState.centro,
                onSeleccion = viewModel::onCentroSeleccionado,
                error = errores[CampoMuestra.CENTRO]
            )
            uiState.centro?.let {
                Text(
                    "Concesión: ${Catalogos.concesionDe(it)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Tinta.secundaria
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectorDesplegable(
                    etiqueta = "Tren",
                    opciones = uiState.trenes,
                    seleccionada = uiState.tren,
                    onSeleccion = viewModel::onTrenSeleccionado,
                    modifier = Modifier.weight(1f),
                    error = errores[CampoMuestra.TREN]
                )
                SelectorDesplegable(
                    etiqueta = "Línea",
                    opciones = uiState.lineas,
                    seleccionada = uiState.linea,
                    onSeleccion = viewModel::onLineaSeleccionada,
                    textoDe = { "Línea $it" },
                    modifier = Modifier.weight(1f),
                    error = errores[CampoMuestra.LINEA]
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = uiState.longitudTramoTexto,
                onValueChange = viewModel::onLongitudChange,
                label = { Text("Longitud del tramo (cm)") },
                placeholder = { Text("Ej: 950") },
                singleLine = true,
                isError = errores[CampoMuestra.TRAMO] != null,
                supportingText = errores[CampoMuestra.TRAMO]?.let { mensaje -> @Composable { Text(mensaje) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campo_tramo")
            )
            Spacer(modifier = Modifier.height(8.dp))
            // Fecha del muestreo: por defecto, la hora de la foto; se puede cambiar el día.
            OutlinedTextField(
                value = uiState.fechaHora?.format(FORMATO_FECHA_MUESTREO) ?: "Se registra al agregar la foto",
                onValueChange = {},
                readOnly = true,
                label = { Text("Fecha y hora del muestreo") },
                isError = errores[CampoMuestra.FECHA] != null,
                supportingText = errores[CampoMuestra.FECHA]?.let { mensaje -> @Composable { Text(mensaje) } },
                trailingIcon = {
                    IconButton(onClick = { mostrarCalendario = true }) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Cambiar fecha")
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campo_fecha")
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text("2. Agrega una foto de la línea", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            FotoMuestraBox(
                fotoPath = uiState.fotoPath,
                cargando = uiState.cargandoFoto,
                onClick = { mostrarSelectorFoto = true }
            )
            (uiState.errorFoto ?: errores[CampoMuestra.FOTO])?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Siempre habilitado: al tocarlo se muestran los errores bajo cada campo.
            Button(
                onClick = { if (viewModel.validarPaso1()) onSiguiente() },
                colors = ButtonDefaults.buttonColors(containerColor = AldemarPrincipal),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Siguiente")
            }
        }
    }

    if (mostrarCalendario) {
        CalendarioMuestreo(
            fechaActual = uiState.fechaHora?.toLocalDate(),
            onElegir = {
                viewModel.onFechaSeleccionada(it)
                mostrarCalendario = false
            },
            onCerrar = { mostrarCalendario = false }
        )
    }

    if (mostrarSelectorFoto) {
        SelectorFotoDialog(
            onDismiss = { mostrarSelectorFoto = false },
            onTomarFoto = {
                mostrarSelectorFoto = false
                onAbrirCamara()
            },
            onElegirDeGaleria = {
                mostrarSelectorFoto = false
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }
}

@Composable
private fun FotoMuestraBox(
    fotoPath: String?,
    cargando: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .border(width = 1.dp, color = Color.LightGray, shape = RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            cargando -> CircularProgressIndicator()

            // Coil lee el JPG desde el archivo y lo escala al tamaño del recuadro.
            fotoPath != null -> AsyncImage(
                model = File(fotoPath),
                contentDescription = "Foto de la muestra",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
            )

            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                    tint = Tinta.secundaria,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Selecciona o toma una foto", color = Tinta.principal)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Solo se permite una foto por muestra. Toca para capturarla.",
                    color = Tinta.secundaria,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectorFotoDialog(
    onDismiss: () -> Unit,
    onTomarFoto: () -> Unit,
    onElegirDeGaleria: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar foto") },
        text = { Text("Elige cómo quieres agregar la foto de esta muestra.") },
        confirmButton = {
            TextButton(onClick = onTomarFoto) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tomar foto")
            }
        },
        dismissButton = {
            TextButton(onClick = onElegirDeGaleria) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Elegir de galería")
            }
        }
    )
}

/** Nombres de los 3 pasos del indicador (los usan las 3 pantallas del asistente). */
val PASOS_ASISTENTE = listOf("Línea y foto", "Conteo y revisión", "Guardar")

private val FORMATO_FECHA_MUESTREO: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

/**
 * Calendario de Material 3 para elegir el día del muestreo. No bloquea días
 * futuros a propósito: la regla vive en ValidadorMuestra y su mensaje se ve
 * bajo el campo (la pauta pide probar datos inválidos).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarioMuestreo(
    fechaActual: LocalDate?,
    onElegir: (LocalDate) -> Unit,
    onCerrar: () -> Unit
) {
    val inicial = (fechaActual ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val estado = rememberDatePickerState(initialSelectedDateMillis = inicial)
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { millis ->
                    // El DatePicker entrega la medianoche UTC del día elegido.
                    onElegir(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                } ?: onCerrar()
            }) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    ) {
        DatePicker(state = estado)
    }
}
