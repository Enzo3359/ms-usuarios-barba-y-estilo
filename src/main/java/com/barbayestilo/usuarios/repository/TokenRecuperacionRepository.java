package com.barbayestilo.usuarios.repository;

import com.barbayestilo.usuarios.model.TokenRecuperacionContrasena;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TokenRecuperacionRepository extends JpaRepository<TokenRecuperacionContrasena, Long> {
    Optional<TokenRecuperacionContrasena> findByTokenAndUsadoFalse(String token);
}
