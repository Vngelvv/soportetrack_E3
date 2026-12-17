package cl.duoc.soportetrack.usuarios.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

// Paso 1 de la recuperación: POST /api/usuarios/recuperar
public record RecuperarRequest(
        @NotBlank(message = "Ingresa tu correo")
        @Email(message = "El correo no tiene un formato válido") String correo
) {
}
