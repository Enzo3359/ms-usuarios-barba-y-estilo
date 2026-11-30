package com.barbayestilo.usuarios.controller;

import com.barbayestilo.usuarios.dto.RespuestaPerfil;
import com.barbayestilo.usuarios.dto.SolicitudActualizarPerfil;
import com.barbayestilo.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/perfil")
    public RespuestaPerfil obtenerMiPerfil(Authentication authentication) {
        return usuarioService.obtenerPerfil(authentication.getName());
    }

    @PutMapping("/perfil")
    public RespuestaPerfil actualizarMiPerfil(Authentication authentication, @Valid @RequestBody SolicitudActualizarPerfil request) {
        return usuarioService.actualizarPerfil(authentication.getName(), request);
    }
}
