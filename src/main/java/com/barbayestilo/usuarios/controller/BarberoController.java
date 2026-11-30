package com.barbayestilo.usuarios.controller;

import com.barbayestilo.usuarios.dto.RespuestaBarberoPublico;
import com.barbayestilo.usuarios.service.UsuarioService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/barberos")
public class BarberoController {

    private final UsuarioService usuarioService;

    public BarberoController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<RespuestaBarberoPublico> listar() {
        return usuarioService.listarBarberos();
    }
}
