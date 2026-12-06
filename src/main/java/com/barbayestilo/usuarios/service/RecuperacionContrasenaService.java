package com.barbayestilo.usuarios.service;

import com.barbayestilo.usuarios.dto.SolicitudRecuperarContrasena;
import com.barbayestilo.usuarios.dto.SolicitudRestablecerContrasena;
import com.barbayestilo.usuarios.exception.EnvioCorreoException;
import com.barbayestilo.usuarios.exception.TokenInvalidoException;
import com.barbayestilo.usuarios.model.TokenRecuperacionContrasena;
import com.barbayestilo.usuarios.model.Usuario;
import com.barbayestilo.usuarios.repository.TokenRecuperacionRepository;
import com.barbayestilo.usuarios.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RecuperacionContrasenaService {

    private static final int MINUTOS_VALIDEZ = 30;

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacionRepository tokenRecuperacionRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    // Respuesta siempre genérica (no revela si el correo existe): mismo criterio que
    // AutenticacionService.iniciarSesion usa con las credenciales de login.
    public void solicitarRecuperacion(SolicitudRecuperarContrasena request) {
        String correo = request.getCorreo().trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo).orElse(null);
        if (usuario == null) {
            return;
        }

        String token = UUID.randomUUID().toString();
        TokenRecuperacionContrasena tokenRecuperacion = TokenRecuperacionContrasena.builder()
                .usuarioId(usuario.getId())
                .token(token)
                .expiraEn(Instant.now().plus(MINUTOS_VALIDEZ, ChronoUnit.MINUTES))
                .usado(false)
                .build();
        tokenRecuperacionRepository.save(tokenRecuperacion);

        String enlace = frontendUrl + "/restablecer-contrasena?token=" + token;
        try {
            emailService.enviarCorreoRecuperacion(usuario.getCorreo(), usuario.getNombre(), enlace);
        } catch (MailException ex) {
            throw new EnvioCorreoException("No se pudo enviar el correo de recuperación. Intenta de nuevo más tarde.");
        }
    }

    public void restablecerContrasena(SolicitudRestablecerContrasena request) {
        TokenRecuperacionContrasena tokenRecuperacion = tokenRecuperacionRepository
                .findByTokenAndUsadoFalse(request.getToken())
                .orElseThrow(() -> new TokenInvalidoException("El enlace de recuperación no es válido o ya fue usado."));

        if (tokenRecuperacion.getExpiraEn().isBefore(Instant.now())) {
            throw new TokenInvalidoException("El enlace de recuperación expiró. Solicita uno nuevo.");
        }

        Usuario usuario = usuarioRepository.findById(tokenRecuperacion.getUsuarioId())
                .orElseThrow(() -> new TokenInvalidoException("El enlace de recuperación no es válido."));

        usuario.setContrasenaHash(passwordEncoder.encode(request.getNuevaContrasena()));
        usuarioRepository.save(usuario);

        tokenRecuperacion.setUsado(true);
        tokenRecuperacionRepository.save(tokenRecuperacion);
    }
}
