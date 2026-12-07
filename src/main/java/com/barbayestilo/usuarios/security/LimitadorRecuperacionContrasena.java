package com.barbayestilo.usuarios.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Limita cuántas veces se puede pedir el correo de recuperación de contraseña, por correo
 * destino y por IP, en una ventana de tiempo. Sin esto, cualquiera podía floodear la bandeja
 * de entrada de otra persona (y la cuota de envío de Gmail del sistema) sin ningún límite.
 *
 * En memoria: alcanza para una sola instancia (igual que LimitadorIntentosLogin).
 */
@Component
public class LimitadorRecuperacionContrasena {

    private static final int MAX_SOLICITUDES_CORREO = 3;
    private static final int MAX_SOLICITUDES_IP = 10;
    private static final long MINUTOS_VENTANA = 15;

    private record Estado(AtomicInteger solicitudes, AtomicReference<Instant> inicioVentana) {
        static Estado nuevo() {
            return new Estado(new AtomicInteger(0), new AtomicReference<>(Instant.now()));
        }
    }

    private final ConcurrentHashMap<String, Estado> estadosPorCorreo = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Estado> estadosPorIp = new ConcurrentHashMap<>();

    public boolean permitida(String correo, String ip) {
        return registrarYVerificar(estadosPorCorreo, correo, MAX_SOLICITUDES_CORREO)
                && registrarYVerificar(estadosPorIp, ip, MAX_SOLICITUDES_IP);
    }

    private boolean registrarYVerificar(ConcurrentHashMap<String, Estado> estados, String clave, int maxSolicitudes) {
        Estado estado = estados.computeIfAbsent(clave, c -> Estado.nuevo());

        Instant ahora = Instant.now();
        if (ahora.isAfter(estado.inicioVentana().get().plusSeconds(MINUTOS_VENTANA * 60))) {
            estado.inicioVentana().set(ahora);
            estado.solicitudes().set(0);
        }

        return estado.solicitudes().incrementAndGet() <= maxSolicitudes;
    }

    @Scheduled(fixedRate = 10 * 60 * 1000)
    void limpiarEstadosVencidos() {
        Instant limite = Instant.now().minusSeconds(MINUTOS_VENTANA * 60);
        estadosPorCorreo.entrySet().removeIf(entry -> entry.getValue().inicioVentana().get().isBefore(limite));
        estadosPorIp.entrySet().removeIf(entry -> entry.getValue().inicioVentana().get().isBefore(limite));
    }
}
