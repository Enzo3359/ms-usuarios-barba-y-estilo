package com.barbayestilo.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudActualizarPerfil {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 255, message = "El nombre es demasiado largo")
    private String nombre;

    @Size(max = 50, message = "El teléfono es demasiado largo")
    private String telefono;

    @Size(max = 255, message = "La especialidad es demasiado larga")
    private String especialidad;

    @Size(max = 2000, message = "La descripción es demasiado larga")
    private String descripcion;
}
