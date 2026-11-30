package com.barbayestilo.usuarios.service;

import com.barbayestilo.usuarios.dto.RespuestaBarberoPublico;
import com.barbayestilo.usuarios.dto.RespuestaCuentaCreada;
import com.barbayestilo.usuarios.dto.SolicitudActualizarPerfil;
import com.barbayestilo.usuarios.dto.RespuestaPerfil;
import com.barbayestilo.usuarios.dto.SolicitudCrearBarbero;
import com.barbayestilo.usuarios.exception.CorreoInvalidoException;
import com.barbayestilo.usuarios.exception.CorreoYaRegistradoException;
import com.barbayestilo.usuarios.exception.UsuarioNoEncontradoException;
import com.barbayestilo.usuarios.model.Barbero;
import com.barbayestilo.usuarios.model.Propietario;
import com.barbayestilo.usuarios.model.Rol;
import com.barbayestilo.usuarios.model.Usuario;
import com.barbayestilo.usuarios.repository.BarberoRepository;
import com.barbayestilo.usuarios.repository.PropietarioRepository;
import com.barbayestilo.usuarios.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BarberoRepository barberoRepository;
    private final PropietarioRepository propietarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            BarberoRepository barberoRepository,
            PropietarioRepository propietarioRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.barberoRepository = barberoRepository;
        this.propietarioRepository = propietarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public RespuestaPerfil obtenerPerfil(String correo) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new UsuarioNoEncontradoException(correo));

        if (usuario.getRol() == Rol.BARBERO) {
            Barbero barbero = barberoRepository.findByUsuario_CorreoIgnoreCase(correo)
                    .orElseThrow(() -> new UsuarioNoEncontradoException(correo));
            return new RespuestaPerfil(
                    usuario.getNombre(), usuario.getCorreo(), usuario.getRol(),
                    barbero.getTelefono(), barbero.getEspecialidad(), barbero.getDescripcion(),
                    barbero.getImagenUrl(), barbero.isNotificaciones()
            );
        }

        if (usuario.getRol() == Rol.PROPIETARIO) {
            Propietario propietario = propietarioRepository.findByUsuario_CorreoIgnoreCase(correo)
                    .orElseThrow(() -> new UsuarioNoEncontradoException(correo));
            return new RespuestaPerfil(
                    usuario.getNombre(), usuario.getCorreo(), usuario.getRol(),
                    propietario.getTelefono(), null, null, null, propietario.isNotificaciones()
            );
        }

        return new RespuestaPerfil(usuario.getNombre(), usuario.getCorreo(), usuario.getRol(), null, null, null, null, null);
    }

    @Transactional
    public RespuestaPerfil actualizarPerfil(String correo, SolicitudActualizarPerfil request) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new UsuarioNoEncontradoException(correo));

        usuario.setNombre(request.nombre());
        usuarioRepository.save(usuario);

        if (usuario.getRol() == Rol.BARBERO) {
            Barbero barbero = barberoRepository.findByUsuario_CorreoIgnoreCase(correo)
                    .orElseThrow(() -> new UsuarioNoEncontradoException(correo));
            barbero.setTelefono(request.telefono());
            barbero.setEspecialidad(request.especialidad());
            barbero.setDescripcion(request.descripcion());
            barberoRepository.save(barbero);
        } else if (usuario.getRol() == Rol.PROPIETARIO) {
            Propietario propietario = propietarioRepository.findByUsuario_CorreoIgnoreCase(correo)
                    .orElseThrow(() -> new UsuarioNoEncontradoException(correo));
            propietario.setTelefono(request.telefono());
            propietarioRepository.save(propietario);
        }

        return obtenerPerfil(correo);
    }

    public List<RespuestaBarberoPublico> listarBarberos() {
        return barberoRepository.listarConUsuario().stream()
                .map(b -> new RespuestaBarberoPublico(
                        b.getUsuario().getNombre(), b.getUsuario().getCorreo(),
                        b.getTelefono(), b.getEspecialidad(), b.getDescripcion(), b.getImagenUrl()
                ))
                .toList();
    }

    // Solo la propietaria (ya autenticada) puede llegar aquí: ver SecurityConfig.
    // El autoregistro público nunca otorga el rol BARBERO (ver AutenticacionService.determinarRol).
    @Transactional
    public RespuestaCuentaCreada crearBarbero(SolicitudCrearBarbero request) {
        String correo = request.correo().trim().toLowerCase();

        if (!correo.endsWith("@barbayestilo.com")) {
            throw new CorreoInvalidoException("El correo del barbero debe terminar en @barbayestilo.com");
        }
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new CorreoYaRegistradoException(correo);
        }

        Usuario usuario = Usuario.builder()
                .nombre(request.nombre())
                .correo(correo)
                .contrasenaHash(passwordEncoder.encode(request.contrasena()))
                .rol(Rol.BARBERO)
                .build();
        usuario = usuarioRepository.save(usuario);

        Barbero barbero = Barbero.builder()
                .usuario(usuario)
                .telefono("")
                .especialidad("Por definir")
                .descripcion("")
                .notificaciones(true)
                .build();
        barberoRepository.save(barbero);

        return new RespuestaCuentaCreada(usuario.getNombre(), usuario.getCorreo(), usuario.getRol());
    }
}
