package cl.duoc.soportetrack.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Crea los clientes Retrofit (guía de API REST: un objeto singleton con "by lazy").
//
//  - 3 microservicios PROPIOS en Spring Boot (carpeta backend/ del repositorio)
//  - 1 API EXTERNA pública: Nager.Date (feriados de Chile), sin clave de acceso
object RetrofitInstance {

    // 10.0.2.2 = "localhost" del computador visto desde el emulador de Android.
    // En un celular físico cambiar por la IP del PC en la misma red (ej. "192.168.1.15").
    const val IP_SERVIDOR = "10.0.2.2"

    const val URL_USUARIOS = "http://$IP_SERVIDOR:8081/"
    const val URL_SOLICITUDES = "http://$IP_SERVIDOR:8082/"
    const val URL_CATALOGO = "http://$IP_SERVIDOR:8083/"
    const val URL_FERIADOS = "https://date.nager.at/"

    // Si un microservicio está apagado, el error llega en 20 segundos (no se queda "pegado")
    private val cliente: OkHttpClient by lazy {
        val log = HttpLoggingInterceptor()
        log.level = HttpLoggingInterceptor.Level.BASIC // se ve en Logcat (filtro "okhttp")
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(log)
            .build()
    }

    private fun crear(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val usuarioApi: UsuarioApiService by lazy {
        crear(URL_USUARIOS).create(UsuarioApiService::class.java)
    }

    val solicitudApi: SolicitudApiService by lazy {
        crear(URL_SOLICITUDES).create(SolicitudApiService::class.java)
    }

    val catalogoApi: CatalogoApiService by lazy {
        crear(URL_CATALOGO).create(CatalogoApiService::class.java)
    }

    val feriadosApi: FeriadosApiService by lazy {
        crear(URL_FERIADOS).create(FeriadosApiService::class.java)
    }
}
