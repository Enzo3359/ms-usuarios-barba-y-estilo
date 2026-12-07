package com.barbayestilo.usuarios.controller;

import com.barbayestilo.usuarios.dto.RespuestaCuentaCreada;
import com.barbayestilo.usuarios.dto.RespuestaPerfil;
import com.barbayestilo.usuarios.dto.SolicitudActualizarPerfil;
import com.barbayestilo.usuarios.dto.SolicitudCambiarContrasena;
import com.barbayestilo.usuarios.dto.SolicitudCrearBarbero;
import com.barbayestilo.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/perfil")
    public RespuestaPerfil obtenerMiPerfil(Authentication authentication) {
        return usuarioService.obtenerPerfil(authentication.getName());
    }

    @PutMapping("/perfil")
    public RespuestaPerfil actualizarMiPerfil(Authentication authentication, @Valid @RequestBody SolicitudActualizarPerfil request) {
        return usuarioService.actualizarPerfil(authentication.getName(), request);
    }

    @PostMapping("/perfil/contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarContrasena(Authentication authentication, @Valid @RequestBody SolicitudCambiarContrasena request) {
        usuarioService.cambiarContrasena(authentication.getName(), request);
    }

    // Solo PROPIETARIO (restringido en SecurityConfig): crea la cuenta real de un barbero nuevo.
    @PostMapping("/barberos")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaCuentaCreada crearBarbero(@Valid @RequestBody SolicitudCrearBarbero request) {
        return usuarioService.crearBarbero(request);
    }
}
