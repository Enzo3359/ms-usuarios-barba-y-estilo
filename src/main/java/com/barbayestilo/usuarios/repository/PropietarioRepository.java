package com.barbayestilo.usuarios.repository;

import com.barbayestilo.usuarios.model.Propietario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PropietarioRepository extends JpaRepository<Propietario, Long> {
    Optional<Propietario> findByUsuario_CorreoIgnoreCase(String correo);
}
