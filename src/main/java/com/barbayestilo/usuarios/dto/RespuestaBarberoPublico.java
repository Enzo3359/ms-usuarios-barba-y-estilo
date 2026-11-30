package com.barbayestilo.usuarios.dto;

public record RespuestaBarberoPublico(
        String nombre,
        String correo,
        String telefono,
        String especialidad,
        String descripcion,
        String imagenUrl
) {
}
