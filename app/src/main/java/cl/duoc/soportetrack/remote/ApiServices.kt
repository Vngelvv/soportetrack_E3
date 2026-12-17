package cl.duoc.soportetrack.remote

import cl.duoc.soportetrack.model.Feriado
import cl.duoc.soportetrack.model.LoginRequest
import cl.duoc.soportetrack.model.MensajeRespuesta
import cl.duoc.soportetrack.model.RecuperarRequest
import cl.duoc.soportetrack.model.RestablecerRequest
import cl.duoc.soportetrack.model.ServicioCatalogo
import cl.duoc.soportetrack.model.SolicitudDto
import cl.duoc.soportetrack.model.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// ===== Microservicio propio: ms-usuarios (puerto 8081) =====
interface UsuarioApiService {

    @POST("api/usuarios/login")
    suspend fun login(@Body datos: LoginRequest): Usuario

    @GET("api/usuarios")
    suspend fun listar(@Query("perfil") perfil: String? = null): List<Usuario>

    // Registro de usuario y creación desde el administrador
    @POST("api/usuarios")
    suspend fun crear(@Body usuario: Usuario): Usuario

    // Modificación de perfil
    @PUT("api/usuarios/{id}")
    suspend fun actualizar(@Path("id") id: Int, @Body usuario: Usuario): Usuario

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Int): Response<Unit>

    @POST("api/usuarios/recuperar")
    suspend fun recuperar(@Body datos: RecuperarRequest): MensajeRespuesta

    @POST("api/usuarios/restablecer")
    suspend fun restablecer(@Body datos: RestablecerRequest): MensajeRespuesta
}

// ===== Microservicio propio: ms-solicitudes (puerto 8082) =====
interface SolicitudApiService {

    @GET("api/solicitudes")
    suspend fun listar(): List<SolicitudDto>

    @POST("api/solicitudes")
    suspend fun crear(@Body solicitud: SolicitudDto): SolicitudDto

    @PUT("api/solicitudes/{id}")
    suspend fun actualizar(@Path("id") id: Int, @Body solicitud: SolicitudDto): SolicitudDto

    @DELETE("api/solicitudes/{id}")
    suspend fun eliminar(@Path("id") id: Int): Response<Unit>
}

// ===== Microservicio propio: ms-catalogo (puerto 8083) =====
interface CatalogoApiService {

    @GET("api/servicios")
    suspend fun listar(): List<ServicioCatalogo>
}

// ===== API EXTERNA pública: Nager.Date =====
// https://date.nager.at/api/v3/NextPublicHolidays/CL -> próximos feriados de Chile
interface FeriadosApiService {

    @GET("api/v3/NextPublicHolidays/{pais}")
    suspend fun proximosFeriados(@Path("pais") pais: String = "CL"): List<Feriado>
}
