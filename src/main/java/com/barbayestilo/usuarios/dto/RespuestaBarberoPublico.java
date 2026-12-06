package com.barbayestilo.usuarios.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RespuestaBarberoPublico {

    private String nombre;
    private String correo;
    private String telefono;
    private String especialidad;
    private String descripcion;
    private String imagenUrl;
}
