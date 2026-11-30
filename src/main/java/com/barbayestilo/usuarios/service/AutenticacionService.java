package com.barbayestilo.usuarios.service;

import com.barbayestilo.usuarios.dto.RespuestaAutenticacion;
import com.barbayestilo.usuarios.dto.SolicitudInicioSesion;
import com.barbayestilo.usuarios.dto.SolicitudRegistro;
import com.barbayestilo.usuarios.exception.CorreoInvalidoException;
import com.barbayestilo.usuarios.exception.CorreoYaRegistradoException;
import com.barbayestilo.usuarios.exception.CredencialesInvalidasException;
import com.barbayestilo.usuarios.model.Barbero;
import com.barbayestilo.usuarios.model.Propietario;
import com.barbayestilo.usuarios.model.Rol;
import com.barbayestilo.usuarios.model.Usuario;
import com.barbayestilo.usuarios.repository.BarberoRepository;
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
    private final BarberoRepository barberoRepository;
    private final PropietarioRepository propietarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LimitadorIntentosLogin limitadorIntentosLogin;

    public AutenticacionService(
            UsuarioRepository usuarioRepository,
            BarberoRepository barberoRepository,
            PropietarioRepository propietarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LimitadorIntentosLogin limitadorIntentosLogin
    ) {
        this.usuarioRepository = usuarioRepository;
        this.barberoRepository = barberoRepository;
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
            throw new CredencialesInvalidasException(
                    usuario == null ? "No existe una cuenta con ese correo." : "Contraseña incorrecta."
            );
        }

        limitadorIntentosLogin.registrarExito(correo);
        return construirRespuesta(usuario);
    }

    private void crearFichaDeRolSiCorresponde(Usuario usuario) {
        if (usuario.getRol() == Rol.BARBERO && barberoRepository.findByUsuario_CorreoIgnoreCase(usuario.getCorreo()).isEmpty()) {
            Barbero barbero = Barbero.builder()
                    .usuario(usuario)
                    .telefono("")
                    .especialidad("Por definir")
                    .descripcion("")
                    .notificaciones(true)
                    .build();
            barberoRepository.save(barbero);
        }

        if (usuario.getRol() == Rol.PROPIETARIO && propietarioRepository.findByUsuario_CorreoIgnoreCase(usuario.getCorreo()).isEmpty()) {
            Propietario propietario = Propietario.builder()
                    .usuario(usuario)
                    .telefono("")
                    .notificaciones(true)
                    .build();
            propietarioRepository.save(propietario);
        }
    }

    private Rol determinarRol(String correo) {
        if (correo.endsWith("@adminbarbayestilo.com")) return Rol.PROPIETARIO;
        if (correo.endsWith("@barbayestilo.com")) return Rol.BARBERO;
        return Rol.CLIENTE;
    }

    private RespuestaAutenticacion construirRespuesta(Usuario usuario) {
        String token = jwtService.generarToken(usuario.getCorreo(), usuario.getNombre(), usuario.getRol().name());
        return new RespuestaAutenticacion(token, usuario.getNombre(), usuario.getCorreo(), usuario.getRol());
    }
}
