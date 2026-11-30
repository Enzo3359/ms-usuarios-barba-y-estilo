package com.barbayestilo.usuarios.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey clave;
    private final long expiracionMs;

    private static final String SECRETO_DE_EJEMPLO = "cambiar-este-secreto-en-produccion-por-uno-largo-y-aleatorio";
    private static final int LARGO_MINIMO = 32;

    public JwtService(
            @Value("${jwt.secret}") String secreto,
            @Value("${jwt.expiration-ms}") long expiracionMs
    ) {
        if (secreto == null || secreto.isBlank()) {
            throw new IllegalStateException("JWT_SECRET no está configurado. Defínelo como variable de entorno antes de iniciar el servicio.");
        }
        if (secreto.equals(SECRETO_DE_EJEMPLO)) {
            throw new IllegalStateException("JWT_SECRET sigue siendo el valor de ejemplo del repositorio. Define uno propio, largo y aleatorio.");
        }
        if (secreto.getBytes(StandardCharsets.UTF_8).length < LARGO_MINIMO) {
            throw new IllegalStateException("JWT_SECRET es demasiado corto (mínimo " + LARGO_MINIMO + " bytes) para firmar con HMAC-SHA de forma segura.");
        }

        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMs = expiracionMs;
    }

    public String generarToken(String correo, String nombre, String rol) {
        Date ahora = new Date();
        Date expiracion = new Date(ahora.getTime() + expiracionMs);

        return Jwts.builder()
                .subject(correo)
                .claim("nombre", nombre)
                .claim("rol", rol)
                .issuedAt(ahora)
                .expiration(expiracion)
                .signWith(clave)
                .compact();
    }

    public Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extraerCorreo(String token) {
        return extraerClaims(token).getSubject();
    }

    public boolean esTokenValido(String token) {
        try {
            Claims claims = extraerClaims(token);
            return claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }
}
