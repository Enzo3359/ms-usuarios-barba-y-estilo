package com.barbayestilo.usuarios.repository;

import com.barbayestilo.usuarios.model.Barbero;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BarberoRepository extends JpaRepository<Barbero, Long> {
    Optional<Barbero> findByUsuario_CorreoIgnoreCase(String correo);

    @Query("SELECT b FROM Barbero b JOIN FETCH b.usuario ORDER BY b.usuario.nombre")
    List<Barbero> listarConUsuario();
}
