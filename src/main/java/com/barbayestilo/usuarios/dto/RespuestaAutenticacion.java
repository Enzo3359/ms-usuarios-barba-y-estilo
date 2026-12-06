package com.barbayestilo.usuarios.dto;

import com.barbayestilo.usuarios.model.Rol;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RespuestaAutenticacion {

    private String token;
    private String nombre;
    private String correo;
    private Rol rol;
}
