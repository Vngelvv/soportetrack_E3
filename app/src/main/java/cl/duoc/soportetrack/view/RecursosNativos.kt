package cl.duoc.soportetrack.view

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import cl.duoc.soportetrack.model.EvidenciaFicticia
import cl.duoc.soportetrack.model.evidenciaDesdeFoto
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

// ===================================================================
//  RECURSOS NATIVOS DEL DISPOSITIVO
//   1) Cámara: tomar una foto de evidencia (permiso CAMERA en tiempo de ejecución)
//   2) Galería: elegir una imagen con el selector de fotos del sistema (no requiere permiso)
//   3) Cámara como lector de códigos QR (ZXing) + generación del QR de cada solicitud
// ===================================================================

// Acciones que la pantalla puede ejecutar con un botón
class AccionesFoto(
    val tomarFoto: () -> Unit,
    val elegirDeGaleria: () -> Unit
)

@Composable
fun rememberAccionesFoto(
    onFoto: (EvidenciaFicticia) -> Unit,
    onError: (String) -> Unit
): AccionesFoto {
    val context = LocalContext.current

    // Ruta del archivo donde la cámara guardará la foto (sobrevive si la pantalla gira)
    var rutaPendiente by rememberSaveable { mutableStateOf("") }

    // Abre la app de cámara y espera el resultado (true = foto tomada)
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val archivo = File(rutaPendiente)
        if (tomada && archivo.exists() && archivo.length() > 0) {
            try {
                ajustarFoto(archivo)
                onFoto(evidenciaDesdeFoto(archivo.name, archivo.length(), Uri.fromFile(archivo).toString()))
            } catch (e: IOException) {
                onError("No se pudo guardar la foto: ${e.message}")
            }
        } else {
            onError("No se tomó ninguna foto")
        }
    }

    fun abrirCamara() {
        try {
            val archivo = crearArchivoEvidencia(context)
            rutaPendiente = archivo.absolutePath
            camara.launch(uriParaCamara(context, archivo))
        } catch (e: Exception) {
            // Ej.: el dispositivo no tiene una app de cámara
            onError("No se pudo abrir la cámara: ${e.message}")
        }
    }

    // Solicitud del permiso CAMERA (Android 6+). Si se niega, se informa en pantalla.
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) {
            abrirCamara()
        } else {
            onError("Permiso de cámara denegado. Puedes activarlo en Ajustes > Apps > SoporteTrack")
        }
    }

    // Selector de fotos del sistema: solo imágenes
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                val archivo = copiarAEvidencias(context, uri)
                ajustarFoto(archivo)
                onFoto(evidenciaDesdeFoto(archivo.name, archivo.length(), Uri.fromFile(archivo).toString()))
            } catch (e: IOException) {
                onError("No se pudo leer la imagen seleccionada")
            }
        }
    }

    return AccionesFoto(
        tomarFoto = {
            if (tienePermisoCamara(context)) abrirCamara() else permiso.launch(Manifest.permission.CAMERA)
        },
        elegirDeGaleria = {
            galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    )
}

fun tienePermisoCamara(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
}

// Archivo nuevo en la carpeta interna filesDir/evidencias (declarada en res/xml/file_paths.xml)
fun crearArchivoEvidencia(context: Context): File {
    val carpeta = File(context.filesDir, "evidencias")
    if (!carpeta.exists()) carpeta.mkdirs()
    return File(carpeta, "foto_${System.currentTimeMillis()}.jpg")
}

// La cámara es otra app: se le entrega una Uri segura (content://) con FileProvider
fun uriParaCamara(context: Context, archivo: File): Uri {
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
}

// Copia la imagen elegida en la galería a la carpeta de la app (el permiso de lectura es temporal)
fun copiarAEvidencias(context: Context, uri: Uri): File {
    val destino = crearArchivoEvidencia(context)
    val entrada = context.contentResolver.openInputStream(uri) ?: throw IOException("Imagen no disponible")
    entrada.use { input ->
        FileOutputStream(destino).use { output -> input.copyTo(output) }
    }
    return destino
}

// Ajuste de carga: reduce la foto a 1280 px como máximo, corrige la rotación y la comprime
// (JPG 80 %). Así la evidencia pesa pocos KB y cumple el límite de 5 MB.
fun ajustarFoto(archivo: File) {
    val opciones = BitmapFactory.Options()
    opciones.inJustDecodeBounds = true
    BitmapFactory.decodeFile(archivo.absolutePath, opciones)

    var escala = 1
    while (opciones.outWidth / escala > 1280 || opciones.outHeight / escala > 1280) {
        escala *= 2
    }
    val lectura = BitmapFactory.Options()
    lectura.inSampleSize = escala
    val original = BitmapFactory.decodeFile(archivo.absolutePath, lectura) ?: throw IOException("Formato de imagen no válido")

    val grados = when (ExifInterface(archivo.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val ajustada = if (grados == 0f) {
        original
    } else {
        val matriz = Matrix()
        matriz.postRotate(grados)
        Bitmap.createBitmap(original, 0, 0, original.width, original.height, matriz, true)
    }
    FileOutputStream(archivo).use { salida ->
        ajustada.compress(Bitmap.CompressFormat.JPEG, 80, salida)
    }
}

// ===================================================================
//  Lector QR (cámara + ZXing)
// ===================================================================

@Composable
fun rememberLectorQr(
    onLeido: (String) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current

    val lector = rememberLauncherForActivityResult(ScanContract()) { resultado ->
        // contents == null cuando el usuario vuelve atrás sin escanear
        val texto = resultado.contents
        if (texto != null) onLeido(texto)
    }

    val opciones = ScanOptions()
        .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
        .setPrompt("Apunta al código QR de la solicitud")
        .setBeepEnabled(true)
        .setOrientationLocked(false)

    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) lector.launch(opciones) else onError("Se necesita el permiso de cámara para leer códigos QR")
    }

    return {
        if (tienePermisoCamara(context)) lector.launch(opciones) else permiso.launch(Manifest.permission.CAMERA)
    }
}

// Dibuja el código QR que contiene el texto indicado (ej. "SOL-0003")
@Composable
fun CodigoQr(texto: String) {
    val imagen = remember(texto) {
        try {
            BarcodeEncoder().encodeBitmap(texto, BarcodeFormat.QR_CODE, 480, 480).asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    if (imagen == null) {
        Text("No se pudo generar el código QR", color = MaterialTheme.colorScheme.error)
    } else {
        Image(
            bitmap = imagen,
            contentDescription = "Código QR de $texto",
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
        )
    }
}
