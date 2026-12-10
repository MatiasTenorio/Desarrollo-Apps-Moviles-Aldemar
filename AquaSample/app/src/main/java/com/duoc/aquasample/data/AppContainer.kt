package com.duoc.aquasample.data

import com.duoc.aquasample.data.auth.ServicioCuentasBackend
import com.duoc.aquasample.data.auth.ServicioCuentas
import kotlinx.coroutines.flow.Flow
import com.duoc.aquasample.data.sync.MonitorConexionAndroid
import com.duoc.aquasample.data.sync.MonitorConexion
import okhttp3.OkHttpClient
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import com.duoc.aquasample.data.repository.AlmacenSesionAndroid
import com.duoc.aquasample.data.repository.EliminadorMuestras
import com.duoc.aquasample.data.sync.AlmacenFotosAndroid
import com.duoc.aquasample.data.repository.DirectorioUsuariosRemoto
import com.duoc.aquasample.data.repository.DirectorioUsuarios
import android.content.Context
import androidx.room.Room
import com.duoc.aquasample.data.auth.Autenticador
import com.duoc.aquasample.data.auth.AutenticadorBackend
import com.duoc.aquasample.data.repository.UsuariosRepository
import com.duoc.aquasample.data.repository.UsuariosRepositoryImpl
import dev.insforge.auth.Auth
import dev.insforge.auth.auth
import dev.insforge.createInsforgeClient
import com.duoc.aquasample.BuildConfig
import com.duoc.aquasample.data.remote.AquaSampleApi
import com.duoc.aquasample.data.remote.OpenMeteoApi
import com.duoc.aquasample.data.reporte.GeneradorReporte
import com.duoc.aquasample.data.reporte.GeneradorReportePdf
import com.duoc.aquasample.data.repository.ClimaMarinoRepository
import com.duoc.aquasample.data.repository.ClimaMarinoRepositoryImpl
import com.duoc.aquasample.data.sync.ProgramadorSincronizacion
import com.duoc.aquasample.data.sync.SincronizadorMuestras
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import com.duoc.aquasample.data.local.AquaSampleDatabase
import com.duoc.aquasample.data.repository.FotoRepository
import com.duoc.aquasample.data.repository.FotoRepositoryImpl
import com.duoc.aquasample.data.repository.MuestraRepository
import com.duoc.aquasample.data.repository.MuestraRepositoryImpl
import com.duoc.aquasample.data.repository.SesionRepository


class AppContainer(context: Context) {

    private val database: AquaSampleDatabase = Room.databaseBuilder(
        context.applicationContext,
        AquaSampleDatabase::class.java,
        AquaSampleDatabase.NOMBRE
    )
        .addMigrations(
            AquaSampleDatabase.MIGRACION_2_3,
            AquaSampleDatabase.MIGRACION_3_4,
            AquaSampleDatabase.MIGRACION_4_5
        )
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    val programadorSincronizacion: ProgramadorSincronizacion = ProgramadorSincronizacion(context)

    val monitorConexion: MonitorConexion = MonitorConexionAndroid(context)

    /** Cuántas muestras esperan subir al backend (para el aviso sin conexión). */
    val pendientesSync: Flow<Int> by lazy { database.muestraDao().observarCantidadPendientes() }

    val muestraRepository: MuestraRepository by lazy {
        MuestraRepositoryImpl(
            dao = database.muestraDao(),
            alCambiarDatos = programadorSincronizacion::sincronizarPronto
        )
    }

    private val api: AquaSampleApi by lazy {
        // Cada petición al backend lleva el token de la sesión. Si el backend
        // responde 401 (token vencido o revocado), se cierra la sesión local y
        // la app vuelve al Login.
        val cliente = OkHttpClient.Builder()
            .addInterceptor { cadena ->
                val pedido = cadena.request()
                val token = sesionRepository.token
                val conToken = if (token != null && pedido.header("Authorization") == null) {
                    pedido.newBuilder().header("Authorization", "Bearer $token").build()
                } else {
                    pedido
                }
                val respuesta = cadena.proceed(conToken)
                if (respuesta.code == 401 && token != null && !pedido.url.encodedPath.startsWith("/api/auth/")) {
                    sesionRepository.cerrar()
                }
                respuesta
            }
            .build()
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AquaSampleApi::class.java)
    }

    val sincronizador: SincronizadorMuestras by lazy {
        SincronizadorMuestras(muestraRepository, api, AlmacenFotosAndroid(context))
    }
    val climaMarinoRepository: ClimaMarinoRepository by lazy {
        val openMeteo = Retrofit.Builder()
            .baseUrl(OpenMeteoApi.URL_BASE)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoApi::class.java)
        ClimaMarinoRepositoryImpl(openMeteo)
    }

    val generadorReporte: GeneradorReporte by lazy { GeneradorReportePdf(context.applicationContext) }

    val sesionRepository: SesionRepository = SesionRepository(AlmacenSesionAndroid(context))

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Cierra la sesión local al tiro y avisa al backend para invalidar el token (si hay red). */
    fun cerrarSesion() {
        val token = sesionRepository.token
        sesionRepository.cerrar()
        if (token != null) {
            alcance.launch { runCatching { api.cerrarSesion("Bearer $token") } }
        }
    }


    private val insforgeConfigurado: Boolean =
        BuildConfig.INSFORGE_BASE_URL.isNotBlank() && BuildConfig.INSFORGE_ANON_KEY.isNotBlank()
    private val insforge by lazy {
        if (insforgeConfigurado) {
            createInsforgeClient(BuildConfig.INSFORGE_BASE_URL, BuildConfig.INSFORGE_ANON_KEY) {
                install(Auth)
            }
        } else {
            null
        }
    }

    val autenticador: Autenticador by lazy { AutenticadorBackend(api) }

    val servicioCuentas: ServicioCuentas by lazy { ServicioCuentasBackend(api) }

    val eliminadorMuestras: EliminadorMuestras by lazy { EliminadorMuestras(muestraRepository, api, fotoRepository) }

    val directorioUsuarios: DirectorioUsuarios by lazy { DirectorioUsuariosRemoto(api, sesionRepository) }

    val usuariosRepository: UsuariosRepository by lazy {
        UsuariosRepositoryImpl(
            api = api,
            crearEnInsforge = { correo, clave, nombre ->
                val cliente = insforge ?: throw IllegalStateException("Falta configurar Insforge en local.properties")
                cliente.auth.signUp(email = correo, password = clave, name = nombre)
            }
        )
    }

    val fotoRepository: FotoRepository = FotoRepositoryImpl(context)
}
