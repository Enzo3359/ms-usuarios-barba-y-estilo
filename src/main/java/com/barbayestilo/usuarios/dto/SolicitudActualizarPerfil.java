package com.barbayestilo.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

public record SolicitudActualizarPerfil(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,

        String telefono,
        String especialidad,
        String descripcion
) {
}
