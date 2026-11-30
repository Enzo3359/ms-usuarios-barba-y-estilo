package com.barbayestilo.usuarios.controller;

import com.barbayestilo.usuarios.dto.RespuestaAutenticacion;
import com.barbayestilo.usuarios.dto.SolicitudInicioSesion;
import com.barbayestilo.usuarios.dto.SolicitudRegistro;
import com.barbayestilo.usuarios.service.AutenticacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/autenticacion")
public class AutenticacionController {

    private final AutenticacionService autenticacionService;

    public AutenticacionController(AutenticacionService autenticacionService) {
        this.autenticacionService = autenticacionService;
    }

    @PostMapping("/registro")
    public ResponseEntity<RespuestaAutenticacion> registrar(@Valid @RequestBody SolicitudRegistro request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(autenticacionService.registrar(request));
    }

    @PostMapping("/iniciar-sesion")
    public ResponseEntity<RespuestaAutenticacion> iniciarSesion(@Valid @RequestBody SolicitudInicioSesion request) {
        return ResponseEntity.ok(autenticacionService.iniciarSesion(request));
    }
}
