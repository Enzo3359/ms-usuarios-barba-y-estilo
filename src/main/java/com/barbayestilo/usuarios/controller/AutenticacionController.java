package com.barbayestilo.usuarios.controller;

import com.barbayestilo.usuarios.dto.RespuestaAutenticacion;
import com.barbayestilo.usuarios.dto.SolicitudInicioSesion;
import com.barbayestilo.usuarios.dto.SolicitudRecuperarContrasena;
import com.barbayestilo.usuarios.dto.SolicitudRegistro;
import com.barbayestilo.usuarios.dto.SolicitudRestablecerContrasena;
import com.barbayestilo.usuarios.service.AutenticacionService;
import com.barbayestilo.usuarios.service.RecuperacionContrasenaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/autenticacion")
@RequiredArgsConstructor
public class AutenticacionController {

    private final AutenticacionService autenticacionService;
    private final RecuperacionContrasenaService recuperacionContrasenaService;

    @PostMapping("/registro")
    public ResponseEntity<RespuestaAutenticacion> registrar(@Valid @RequestBody SolicitudRegistro request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(autenticacionService.registrar(request));
    }

    @PostMapping("/iniciar-sesion")
    public ResponseEntity<RespuestaAutenticacion> iniciarSesion(@Valid @RequestBody SolicitudInicioSesion request, HttpServletRequest http) {
        return ResponseEntity.ok(autenticacionService.iniciarSesion(request, http.getRemoteAddr()));
    }

    @PostMapping("/recuperar-contrasena")
    public ResponseEntity<Map<String, String>> recuperarContrasena(@Valid @RequestBody SolicitudRecuperarContrasena request, HttpServletRequest http) {
        recuperacionContrasenaService.solicitarRecuperacion(request, http.getRemoteAddr());
        return ResponseEntity.ok(Map.of("mensaje", "Si el correo existe, te enviamos un enlace para restablecer tu contraseña."));
    }

    @PostMapping("/restablecer-contrasena")
    public ResponseEntity<Map<String, String>> restablecerContrasena(@Valid @RequestBody SolicitudRestablecerContrasena request) {
        recuperacionContrasenaService.restablecerContrasena(request);
        return ResponseEntity.ok(Map.of("mensaje", "Tu contraseña fue actualizada correctamente."));
    }
}
