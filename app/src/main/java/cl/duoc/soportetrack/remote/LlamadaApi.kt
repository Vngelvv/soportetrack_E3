package cl.duoc.soportetrack.remote

import cl.duoc.soportetrack.model.ErrorServidorException
import cl.duoc.soportetrack.model.SinConexionException
import cl.duoc.soportetrack.model.SoporteTrackException
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// Ejecuta una llamada a una API y convierte cualquier error en un Result con un mensaje claro.
// Manejo de excepciones con try-catch específicos:
//   IOException   -> no hay conexión / el microservicio está apagado
//   HttpException -> el servidor respondió con error (400, 401, 404, 409...)
//   Exception     -> cualquier otro problema (JSON inválido, etc.)
suspend fun <T> llamarApi(bloque: suspend () -> T): Result<T> {
    return try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e // la corrutina se canceló (ej. se cerró la pantalla): no es un error
    } catch (e: IOException) {
        Result.failure(SinConexionException())
    } catch (e: HttpException) {
        Result.failure(ErrorServidorException(e.code(), leerMensaje(e)))
    } catch (e: Exception) {
        Result.failure(SoporteTrackException("Error inesperado: ${e.message}"))
    }
}

// Los endpoints DELETE responden 204 sin cuerpo: si el código no es 2xx se lanza el error
fun verificar(respuesta: Response<Unit>) {
    if (!respuesta.isSuccessful) {
        throw HttpException(respuesta)
    }
}

// Los microservicios responden {"mensaje": "..."} cuando hay un error
fun leerMensaje(e: HttpException): String {
    val porDefecto = when (e.code()) {
        400 -> "Datos no válidos"
        401 -> "Correo o contraseña incorrectos"
        404 -> "No se encontró el recurso solicitado"
        409 -> "La operación no es válida"
        else -> "Error del servidor (${e.code()})"
    }
    return try {
        val texto = e.response()?.errorBody()?.string() ?: return porDefecto
        val json = Gson().fromJson(texto, Map::class.java)
        json["mensaje"]?.toString() ?: porDefecto
    } catch (otro: Exception) {
        porDefecto
    }
}
