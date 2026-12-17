package cl.duoc.soportetrack.usuarios.model;

import jakarta.validation.constraints.NotBlank;

// Cuerpo de POST /api/usuarios/login
public record LoginRequest(
        @NotBlank(message = "Ingresa tu correo") String correo,
        @NotBlank(message = "Ingresa tu contraseña") String clave
) {
}
