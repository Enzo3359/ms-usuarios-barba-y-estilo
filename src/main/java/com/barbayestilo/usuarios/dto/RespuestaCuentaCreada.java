package com.barbayestilo.usuarios.dto;

import com.barbayestilo.usuarios.model.Rol;

public record RespuestaCuentaCreada(String nombre, String correo, Rol rol) {
}
