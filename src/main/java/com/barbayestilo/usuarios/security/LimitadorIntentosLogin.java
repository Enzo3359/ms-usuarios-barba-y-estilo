package com.barbayestilo.usuarios.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Bloquea el login de un correo tras varios intentos fallidos seguidos.
 * En memoria: alcanza para una sola instancia (suficiente para este proyecto);
 * con varias instancias en producción habría que llevar esto a algo compartido (ej. Redis).
 */
@Component
public class LimitadorIntentosLogin {

    private static final int MAX_INTENTOS = 5;
    private static final long MINUTOS_BLOQUEO = 15;

    private record Estado(AtomicInteger intentos, AtomicReference<Instant> bloqueadoHasta) {
        static Estado nuevo() {
            return new Estado(new AtomicInteger(0), new AtomicReference<>());
        }
    }

    private final ConcurrentHashMap<String, Estado> estadosPorCorreo = new ConcurrentHashMap<>();

    public boolean estaBloqueado(String correo) {
        Estado estado = estadosPorCorreo.get(correo);
        if (estado == null) return false;

        Instant bloqueadoHasta = estado.bloqueadoHasta().get();
        return bloqueadoHasta != null && Instant.now().isBefore(bloqueadoHasta);
    }

    public void registrarFallo(String correo) {
        Estado estado = estadosPorCorreo.computeIfAbsent(correo, c -> Estado.nuevo());
        int intentos = estado.intentos().incrementAndGet();

        if (intentos >= MAX_INTENTOS) {
            estado.bloqueadoHasta().set(Instant.now().plusSeconds(MINUTOS_BLOQUEO * 60));
        }
    }

    public void registrarExito(String correo) {
        estadosPorCorreo.remove(correo);
    }
}
