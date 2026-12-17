package cl.duoc.soportetrack.usuarios.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Paso 2 de la recuperación: POST /api/usuarios/restablecer
public record RestablecerRequest(
        @NotBlank(message = "Ingresa tu correo") String correo,
        @NotBlank(message = "Ingresa el código") String codigo,
        @NotBlank(message = "Ingresa la nueva contraseña")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String nuevaClave
) {
}
