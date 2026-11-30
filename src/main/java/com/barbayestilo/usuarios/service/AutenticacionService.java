package com.barbayestilo.usuarios.service;

import com.barbayestilo.usuarios.dto.RespuestaAutenticacion;
import com.barbayestilo.usuarios.dto.SolicitudInicioSesion;
import com.barbayestilo.usuarios.dto.SolicitudRegistro;
import com.barbayestilo.usuarios.exception.CorreoInvalidoException;
import com.barbayestilo.usuarios.exception.CorreoYaRegistradoException;
import com.barbayestilo.usuarios.exception.CredencialesInvalidasException;
import com.barbayestilo.usuarios.model.Propietario;
import com.barbayestilo.usuarios.model.Rol;
import com.barbayestilo.usuarios.model.Usuario;
import com.barbayestilo.usuarios.repository.PropietarioRepository;
import com.barbayestilo.usuarios.repository.UsuarioRepository;
import com.barbayestilo.usuarios.security.JwtService;
import com.barbayestilo.usuarios.security.LimitadorIntentosLogin;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutenticacionService {

    private final UsuarioRepository usuarioRepository;
    private final PropietarioRepository propietarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LimitadorIntentosLogin limitadorIntentosLogin;

    public AutenticacionService(
            UsuarioRepository usuarioRepository,
            PropietarioRepository propietarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LimitadorIntentosLogin limitadorIntentosLogin
    ) {
        this.usuarioRepository = usuarioRepository;
        this.propietarioRepository = propietarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.limitadorIntentosLogin = limitadorIntentosLogin;
    }

    @Transactional
    public RespuestaAutenticacion registrar(SolicitudRegistro request) {
        String correo = request.correo().trim().toLowerCase();

        if (correo.endsWith("@barbayestilo.cl") || correo.endsWith("@adminbarbayestilo.cl")) {
            throw new CorreoInvalidoException("Los correos institucionales deben terminar en .com, no en .cl.");
        }

        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new CorreoYaRegistradoException(correo);
        }

        Rol rol = determinarRol(correo);

        Usuario usuario = Usuario.builder()
                .nombre(request.nombre())
                .correo(correo)
                .contrasenaHash(passwordEncoder.encode(request.contrasena()))
                .rol(rol)
                .build();
        usuario = usuarioRepository.save(usuario);

        crearFichaDeRolSiCorresponde(usuario);

        return construirRespuesta(usuario);
    }

    public RespuestaAutenticacion iniciarSesion(SolicitudInicioSesion request) {
        String correo = request.correo().trim().toLowerCase();

        if (limitadorIntentosLogin.estaBloqueado(correo)) {
            throw new CredencialesInvalidasException("Demasiados intentos fallidos. Intenta de nuevo en unos minutos.");
        }

        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo).orElse(null);

        if (usuario == null || !passwordEncoder.matches(request.contrasena(), usuario.getContrasenaHash())) {
            limitadorIntentosLogin.registrarFallo(correo);
            // Mensaje genérico a propósito: decir "no existe esa cuenta" permitiría a cualquiera
            // comprobar, correo por correo, quién está registrado en el sistema.
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos.");
        }

        limitadorIntentosLogin.registrarExito(correo);
        return construirRespuesta(usuario);
    }

    // El autoregistro solo puede terminar en CLIENTE o, una vez, en PROPIETARIO (ver determinarRol).
    // La ficha de BARBERO se crea aparte, en UsuarioService.crearBarbero().
    private void crearFichaDeRolSiCorresponde(Usuario usuario) {
        if (usuario.getRol() == Rol.PROPIETARIO && propietarioRepository.findByUsuario_CorreoIgnoreCase(usuario.getCorreo()).isEmpty()) {
            Propietario propietario = Propietario.builder()
                    .usuario(usuario)
                    .telefono("")
                    .notificaciones(true)
                    .build();
            propietarioRepository.save(propietario);
        }
    }

    // El autoregistro NUNCA otorga BARBERO: cualquiera podría escribir el correo que quisiera
    // y pedir ese rol (escalación de privilegios). Las cuentas de barbero las crea la propietaria
    // ya autenticada, vía UsuarioService.crearBarbero(). PROPIETARIO solo se otorga una vez, al
    // arrancar el sistema por primera vez (todavía no existe ninguna) — después de eso, ni
    // siquiera un correo @adminbarbayestilo.com alcanza para volver a obtenerlo por esta vía.
    private Rol determinarRol(String correo) {
        if (correo.endsWith("@adminbarbayestilo.com") && propietarioRepository.count() == 0) {
            return Rol.PROPIETARIO;
        }
        return Rol.CLIENTE;
    }

    private RespuestaAutenticacion construirRespuesta(Usuario usuario) {
        String token = jwtService.generarToken(usuario.getCorreo(), usuario.getNombre(), usuario.getRol().name());
        return new RespuestaAutenticacion(token, usuario.getNombre(), usuario.getCorreo(), usuario.getRol());
    }
}
