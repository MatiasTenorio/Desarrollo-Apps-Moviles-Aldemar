package com.duoc.aquasample.data.repository

import java.util.Locale
import java.time.format.DateTimeFormatter
import java.time.LocalDateTime
import com.duoc.aquasample.data.model.Catalogos
import com.duoc.aquasample.data.model.Coordenada
import com.duoc.aquasample.data.remote.ActualOpenMeteo
import com.duoc.aquasample.data.remote.OpenMeteoApi
import java.io.IOException
import retrofit2.HttpException

data class CondicionesMarinas(
    val centro: String,
    val hora: String?,
    val alturaOlaM: Double?,
    val periodoOlaS: Double?,
    val temperaturaMarC: Double?,
    val corrienteKmh: Double?
) {
    val sinDatos: Boolean
        get() = alturaOlaM == null && periodoOlaS == null && temperaturaMarC == null && corrienteKmh == null
}

/**
 * Aviso que acompaña los datos de Open-Meteo: son estimaciones de un modelo
 * para un punto cercano, no mediciones hechas en el centro (lo exige la pauta).
 */
fun avisoReferencial(condiciones: CondicionesMarinas): String {
    val punto = Catalogos.coordenadas[condiciones.centro]?.let {
        "%.2f° S, %.2f° O".format(Locale.forLanguageTag("es-CL"), -it.latitud, -it.longitud)
    } ?: "punto aproximado"
    val hora = condiciones.hora
        ?.let { runCatching { LocalDateTime.parse(it).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) }.getOrNull() }
    return "Estimación referencial del modelo Open-Meteo Marine, no es una medición del centro. " +
        "Punto aprox.: $punto" + (hora?.let { " · Dato de $it" } ?: "")
}

fun interface ClimaMarinoRepository {
    suspend fun obtener(centro: String): Result<CondicionesMarinas>
}

internal fun ActualOpenMeteo?.aCondiciones(centro: String): CondicionesMarinas = CondicionesMarinas(
    centro = centro,
    hora = this?.time,
    alturaOlaM = this?.alturaOla,
    periodoOlaS = this?.periodoOla,
    temperaturaMarC = this?.temperaturaMar,
    corrienteKmh = this?.velocidadCorriente
)

class ClimaMarinoRepositoryImpl(
    private val api: OpenMeteoApi,
    private val coordenadas: Map<String, Coordenada> = Catalogos.coordenadas
) : ClimaMarinoRepository {

    override suspend fun obtener(centro: String): Result<CondicionesMarinas> {
        val punto = coordenadas[centro]
            ?: return Result.failure(IllegalArgumentException("No hay ubicación registrada para $centro"))
        return try {
            val respuesta = api.condicionesActuales(punto.latitud, punto.longitud)
            Result.success(respuesta.current.aCondiciones(centro))
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: HttpException) {
            Result.failure(e)
        }
    }
}
