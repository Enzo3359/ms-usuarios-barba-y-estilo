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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class AutenticacionService {

    // Protege el bootstrap de la propietaria (ver registrarPropietarioBootstrap): sin esto, dos
    // registros simultáneos con el mismo correo @adminbarbayestilo.com podrían leer "todavía no
    // existe ninguna" al mismo tiempo y terminar creando dos propietarias.
    private static final Object LOCK_BOOTSTRAP_PROPIETARIO = new Object();

    private final UsuarioRepository usuarioRepository;
    private final PropietarioRepository propietarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LimitadorIntentosLogin limitadorIntentosLogin;
    private final TransactionTemplate transaccionNueva;

    public AutenticacionService(
            UsuarioRepository usuarioRepository,
            PropietarioRepository propietarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LimitadorIntentosLogin limitadorIntentosLogin,
            PlatformTransactionManager transactionManager
    ) {
        this.usuarioRepository = usuarioRepository;
        this.propietarioRepository = propietarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.limitadorIntentosLogin = limitadorIntentosLogin;
        this.transaccionNueva = new TransactionTemplate(transactionManager);
        this.transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // Sin @Transactional a propósito: registrarCliente hace un único INSERT (ya atómico por sí
    // solo, vía el repositorio) y registrarPropietarioBootstrap maneja su propia transacción
    // (REQUIRES_NEW). Si este método tuviera además su propia transacción, ya estaría reteniendo
    // una conexión del pool antes de entrar al REQUIRES_NEW, que pide una segunda — con varios
    // registros @adminbarbayestilo.com a la vez eso puede agotar el pool completo (DoS).
    public RespuestaAutenticacion registrar(SolicitudRegistro request) {
        String correo = request.getCorreo().trim().toLowerCase();

        if (correo.endsWith("@barbayestilo.cl") || correo.endsWith("@adminbarbayestilo.cl")) {
            throw new CorreoInvalidoException("Los correos institucionales deben terminar en .com, no en .cl.");
        }

        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new CorreoYaRegistradoException(correo);
        }

        Usuario usuario = correo.endsWith("@adminbarbayestilo.com")
                ? registrarPropietarioBootstrap(request, correo)
                : registrarCliente(request, correo);

        return construirRespuesta(usuario);
    }

    // @barbayestilo.com queda reservado para el equipo: si cualquiera pudiera autoregistrarse ahí
    // como CLIENTE, podría "ocupar" por adelantado el correo de un futuro barbero y bloquear
    // después a la propietaria cuando intente crear esa cuenta de verdad (ver UsuarioService.crearBarbero).
    private Usuario registrarCliente(SolicitudRegistro request, String correo) {
        if (correo.endsWith("@barbayestilo.com")) {
            throw new CorreoInvalidoException("El correo @barbayestilo.com está reservado para el equipo de barberos.");
        }
        return guardarUsuario(request, correo, Rol.CLIENTE);
    }

    // Solo la primera vez (todavía no existe ninguna propietaria) un correo @adminbarbayestilo.com
    // puede autoregistrarse como PROPIETARIO. El chequeo y el alta van en su propia transacción
    // (REQUIRES_NEW) dentro de un lock, para que confirmen en la base antes de soltar el lock:
    // así dos registros a la vez no pueden leer ambos "todavía no hay propietaria".
    private Usuario registrarPropietarioBootstrap(SolicitudRegistro request, String correo) {
        synchronized (LOCK_BOOTSTRAP_PROPIETARIO) {
            return transaccionNueva.execute(status -> {
                if (propietarioRepository.count() > 0) {
                    throw new CorreoInvalidoException("El correo @adminbarbayestilo.com está reservado para el equipo y ya fue usado.");
                }

                Usuario usuario = guardarUsuario(request, correo, Rol.PROPIETARIO);

                Propietario propietario = Propietario.builder()
                        .usuario(usuario)
                        .telefono("")
                        .notificaciones(true)
                        .build();
                propietarioRepository.save(propietario);

                return usuario;
            });
        }
    }

    private Usuario guardarUsuario(SolicitudRegistro request, String correo, Rol rol) {
        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre())
                .correo(correo)
                .contrasenaHash(passwordEncoder.encode(request.getContrasena()))
                .rol(rol)
                .build();
        return usuarioRepository.save(usuario);
    }

    public RespuestaAutenticacion iniciarSesion(SolicitudInicioSesion request, String ip) {
        String correo = request.getCorreo().trim().toLowerCase();

        if (limitadorIntentosLogin.estaBloqueado(correo, ip)) {
            throw new CredencialesInvalidasException("Demasiados intentos fallidos. Intenta de nuevo en unos minutos.");
        }

        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo).orElse(null);

        if (usuario == null || !passwordEncoder.matches(request.getContrasena(), usuario.getContrasenaHash())) {
            limitadorIntentosLogin.registrarFallo(correo, ip);
            // Mensaje genérico a propósito: decir "no existe esa cuenta" permitiría a cualquiera
            // comprobar, correo por correo, quién está registrado en el sistema.
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos.");
        }

        limitadorIntentosLogin.registrarExito(correo, ip);
        return construirRespuesta(usuario);
    }

    private RespuestaAutenticacion construirRespuesta(Usuario usuario) {
        String token = jwtService.generarToken(usuario.getCorreo(), usuario.getNombre(), usuario.getRol().name());
        return new RespuestaAutenticacion(token, usuario.getNombre(), usuario.getCorreo(), usuario.getRol());
    }
}
