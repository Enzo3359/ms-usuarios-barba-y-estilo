package com.barbayestilo.usuarios.dto;

import com.barbayestilo.usuarios.model.Rol;

public record RespuestaAutenticacion(
        String token,
        String nombre,
        String correo,
        Rol rol
) {
}
