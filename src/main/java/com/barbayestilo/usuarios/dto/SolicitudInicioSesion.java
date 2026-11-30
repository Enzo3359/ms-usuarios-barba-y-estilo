package com.barbayestilo.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

public record SolicitudInicioSesion(
        @NotBlank(message = "El correo es obligatorio")
        String correo,

        @NotBlank(message = "La contraseña es obligatoria")
        String contrasena
) {
}
