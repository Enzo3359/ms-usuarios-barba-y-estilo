package com.barbayestilo.usuarios.service;

import com.barbayestilo.usuarios.dto.RespuestaBarberoPublico;
import com.barbayestilo.usuarios.dto.RespuestaCuentaCreada;
import com.barbayestilo.usuarios.dto.SolicitudActualizarPerfil;
import com.barbayestilo.usuarios.dto.RespuestaPerfil;
import com.barbayestilo.usuarios.dto.SolicitudCambiarContrasena;
import com.barbayestilo.usuarios.dto.SolicitudCrearBarbero;
import com.barbayestilo.usuarios.exception.CorreoInvalidoException;
import com.barbayestilo.usuarios.exception.CorreoYaRegistradoException;
import com.barbayestilo.usuarios.exception.CredencialesInvalidasException;
import com.barbayestilo.usuarios.exception.UsuarioNoEncontradoException;
import com.barbayestilo.usuarios.model.Barbero;
import com.barbayestilo.usuarios.model.Propietario;
import com.barbayestilo.usuarios.model.Rol;
import com.barbayestilo.usuarios.model.Usuario;
import com.barbayestilo.usuarios.repository.BarberoRepository;
import com.barbayestilo.usuarios.repository.PropietarioRepository;
import com.barbayestilo.usuarios.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BarberoRepository barberoRepository;
    private final PropietarioRepository propietarioRepository;
    private final PasswordEncoder passwordEncoder;

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new UsuarioNoEncontradoException(correo));
    }

    private Barbero buscarBarbero(String correo) {
        return barberoRepository.findByUsuario_CorreoIgnoreCase(correo)
                .orElseThrow(() -> new UsuarioNoEncontradoException(correo));
    }

    private Propietario buscarPropietario(String correo) {
        return propietarioRepository.findByUsuario_CorreoIgnoreCase(correo)
                .orElseThrow(() -> new UsuarioNoEncontradoException(correo));
    }

    public RespuestaPerfil obtenerPerfil(String correo) {
        Usuario usuario = buscarUsuario(correo);

        if (usuario.getRol() == Rol.BARBERO) {
            Barbero barbero = buscarBarbero(correo);
            return new RespuestaPerfil(
                    usuario.getNombre(), usuario.getCorreo(), usuario.getRol(),
                    barbero.getTelefono(), barbero.getEspecialidad(), barbero.getDescripcion(),
                    barbero.getImagenUrl(), barbero.isNotificaciones()
            );
        }

        if (usuario.getRol() == Rol.PROPIETARIO) {
            Propietario propietario = buscarPropietario(correo);
            return new RespuestaPerfil(
                    usuario.getNombre(), usuario.getCorreo(), usuario.getRol(),
                    propietario.getTelefono(), null, null, null, propietario.isNotificaciones()
            );
        }

        return new RespuestaPerfil(usuario.getNombre(), usuario.getCorreo(), usuario.getRol(), null, null, null, null, null);
    }

    @Transactional
    public RespuestaPerfil actualizarPerfil(String correo, SolicitudActualizarPerfil request) {
        Usuario usuario = buscarUsuario(correo);

        usuario.setNombre(request.getNombre());
        usuarioRepository.save(usuario);

        if (usuario.getRol() == Rol.BARBERO) {
            Barbero barbero = buscarBarbero(correo);
            barbero.setTelefono(request.getTelefono());
            barbero.setEspecialidad(request.getEspecialidad());
            barbero.setDescripcion(request.getDescripcion());
            barberoRepository.save(barbero);
        } else if (usuario.getRol() == Rol.PROPIETARIO) {
            Propietario propietario = buscarPropietario(correo);
            propietario.setTelefono(request.getTelefono());
            propietarioRepository.save(propietario);
        }

        return obtenerPerfil(correo);
    }

    @Transactional
    public void cambiarContrasena(String correo, SolicitudCambiarContrasena request) {
        Usuario usuario = buscarUsuario(correo);

        if (!passwordEncoder.matches(request.getContrasenaActual(), usuario.getContrasenaHash())) {
            throw new CredencialesInvalidasException("La contraseña actual no es correcta.");
        }

        usuario.setContrasenaHash(passwordEncoder.encode(request.getContrasenaNueva()));
        usuarioRepository.save(usuario);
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
        String correo = request.getCorreo().trim().toLowerCase();

        if (!correo.endsWith("@barbayestilo.com")) {
            throw new CorreoInvalidoException("El correo del barbero debe terminar en @barbayestilo.com");
        }
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new CorreoYaRegistradoException(correo);
        }

        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre())
                .correo(correo)
                .contrasenaHash(passwordEncoder.encode(request.getContrasena()))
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
