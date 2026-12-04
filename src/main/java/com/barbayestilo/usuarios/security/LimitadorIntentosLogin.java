package com.barbayestilo.usuarios.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Bloquea el login tras varios intentos fallidos seguidos, por dos ejes:
 * - por correo (MAX_INTENTOS_CORREO): protege una cuenta puntual de fuerza bruta.
 * - por IP (MAX_INTENTOS_IP, más alto): protege contra alguien que prueba muchos correos
 *   inventados desde la misma IP para no gatillar nunca el límite por correo.
 *
 * En memoria: alcanza para una sola instancia (suficiente para este proyecto);
 * con varias instancias en producción habría que llevar esto a algo compartido (ej. Redis).
 *
 * Los mapas se limpian solos (limpiarEstadosVencidos) para que alguien no pueda hacerlos
 * crecer sin límite probando logins con correos inventados, uno distinto por intento.
 */
@Component
public class LimitadorIntentosLogin {

    private static final int MAX_INTENTOS_CORREO = 5;
    private static final int MAX_INTENTOS_IP = 20;
    private static final long MINUTOS_BLOQUEO = 15;
    private static final long MINUTOS_INACTIVIDAD_PARA_OLVIDAR = 30;

    private record Estado(AtomicInteger intentos, AtomicReference<Instant> bloqueadoHasta, AtomicReference<Instant> ultimaActividad) {
        static Estado nuevo() {
            Instant ahora = Instant.now();
            return new Estado(new AtomicInteger(0), new AtomicReference<>(), new AtomicReference<>(ahora));
        }
    }

    private final ConcurrentHashMap<String, Estado> estadosPorCorreo = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Estado> estadosPorIp = new ConcurrentHashMap<>();

    public boolean estaBloqueado(String correo, String ip) {
        return estaBloqueado(estadosPorCorreo, correo) || estaBloqueado(estadosPorIp, ip);
    }

    public void registrarFallo(String correo, String ip) {
        registrarFallo(estadosPorCorreo, correo, MAX_INTENTOS_CORREO);
        registrarFallo(estadosPorIp, ip, MAX_INTENTOS_IP);
    }

    public void registrarExito(String correo, String ip) {
        estadosPorCorreo.remove(correo);
        // La IP no se limpia en un éxito: un dispositivo compartido (oficina, NAT) que
        // alcanzó el límite por intentos ajenos no debería "resetearse" solo porque
        // alguien distinto, desde la misma IP, acertó su propio login.
    }

    private boolean estaBloqueado(ConcurrentHashMap<String, Estado> estados, String clave) {
        Estado estado = estados.get(clave);
        if (estado == null) return false;

        Instant bloqueadoHasta = estado.bloqueadoHasta().get();
        return bloqueadoHasta != null && Instant.now().isBefore(bloqueadoHasta);
    }

    private void registrarFallo(ConcurrentHashMap<String, Estado> estados, String clave, int maxIntentos) {
        Estado estado = estados.computeIfAbsent(clave, c -> Estado.nuevo());
        estado.ultimaActividad().set(Instant.now());
        int intentos = estado.intentos().incrementAndGet();

        if (intentos >= maxIntentos) {
            estado.bloqueadoHasta().set(Instant.now().plusSeconds(MINUTOS_BLOQUEO * 60));
        }
    }

    @Scheduled(fixedRate = 10 * 60 * 1000)
    void limpiarEstadosVencidos() {
        Instant limite = Instant.now().minusSeconds(MINUTOS_INACTIVIDAD_PARA_OLVIDAR * 60);
        estadosPorCorreo.entrySet().removeIf(entry -> entry.getValue().ultimaActividad().get().isBefore(limite));
        estadosPorIp.entrySet().removeIf(entry -> entry.getValue().ultimaActividad().get().isBefore(limite));
    }
}
