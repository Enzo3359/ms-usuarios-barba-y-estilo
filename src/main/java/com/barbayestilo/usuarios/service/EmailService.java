package com.barbayestilo.usuarios.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void enviarCorreoRecuperacion(String destinatario, String nombre, String enlace) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(destinatario);
        mensaje.setSubject("Recupera tu contraseña - Barba y Estilo");
        mensaje.setText("""
                Hola %s,

                Recibimos una solicitud para restablecer tu contraseña en Barba y Estilo.

                Si fuiste tú, entra al siguiente enlace (válido por 30 minutos):
                %s

                Si no fuiste tú, puedes ignorar este correo: tu contraseña actual sigue funcionando.
                """.formatted(nombre, enlace));
        mailSender.send(mensaje);
    }
}
