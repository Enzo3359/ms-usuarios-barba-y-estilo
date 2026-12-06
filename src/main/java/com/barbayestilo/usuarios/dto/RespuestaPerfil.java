package com.barbayestilo.usuarios.dto;

import com.barbayestilo.usuarios.model.Rol;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RespuestaPerfil {

    private String nombre;
    private String correo;
    private Rol rol;
    private String telefono;
    private String especialidad;
    private String descripcion;
    private String imagenUrl;
    private Boolean notificaciones;
}
