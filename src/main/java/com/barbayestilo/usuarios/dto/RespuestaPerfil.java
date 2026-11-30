package com.barbayestilo.usuarios.dto;

import com.barbayestilo.usuarios.model.Rol;

public record RespuestaPerfil(
        String nombre,
        String correo,
        Rol rol,
        String telefono,
        String especialidad,
        String descripcion,
        String imagenUrl,
        Boolean notificaciones
) {
}
