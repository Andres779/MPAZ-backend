package com.example.reservasapi.service;

import com.example.reservasapi.domain.EstadoReserva;
import com.example.reservasapi.domain.Reserva;
import com.example.reservasapi.domain.TipoEspacio;
import com.example.reservasapi.domain.RolUsuario;
import com.example.reservasapi.domain.Usuario;
import com.example.reservasapi.dto.Dtos.BloqueoRequest;
import com.example.reservasapi.dto.Dtos.CambiarEstadoReservaRequest;
import com.example.reservasapi.dto.Dtos.CrearReservaRequest;
import com.example.reservasapi.repository.ReservaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Reglas de negocio de reservas (trasladadas desde ReservaViewModel de la app). */
@Service
public class ReservaService {

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA_HORA_SOLICITUD = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ReservaRepository repo;
    private final UsuarioService usuarios;
    private final AuditoriaService auditoria;
    private final Clock clock;

    public ReservaService(ReservaRepository repo, UsuarioService usuarios, AuditoriaService auditoria, Clock clock) {
        this.repo = repo;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    public List<Reserva> listar(String solicitanteId) {
        if (solicitanteId == null || solicitanteId.isBlank()) {
            return repo.findAll();
        }
        return repo.findBySolicitanteId(solicitanteId);
    }

    @Transactional
    public Reserva crear(CrearReservaRequest req) {
        Usuario solicitante = usuarios.obtener(req.solicitanteId());
        TipoEspacio espacio = req.espacio();

        // 1. Capacidad
        if (req.cantidadParticipantes() > espacio.getCapacidadMaxima()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La cantidad de participantes (" + req.cantidadParticipantes()
                            + ") supera la capacidad máxima de '" + espacio.getDisplayName()
                            + "' (" + espacio.getCapacidadMaxima() + " personas).");
        }

        // 2. Formato de fecha y horas
        LocalDate fecha = parsearFecha(req.fechaReserva());
        LocalTime inicio = parsearHora(req.horaInicio());
        LocalTime fin = parsearHora(req.horaFin());
        if (!fin.isAfter(inicio)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La hora de término debe ser posterior a la de inicio.");
        }

        // 3. Al menos 24 horas de anticipación
        Duration anticipacion = Duration.between(LocalDateTime.now(clock), LocalDateTime.of(fecha, inicio));
        if (anticipacion.toHours() < 24) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Las reservas deben realizarse con al menos 24 horas de anticipación.");
        }

        // 4. Sin choques de horario
        if (hayConflicto(espacio, req.fechaReserva(), inicio, fin)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "El espacio '" + espacio.getDisplayName() + "' ya se encuentra reservado u ocupado en ese horario.");
        }

        Reserva reserva = new Reserva();
        reserva.setId(generarId("RES"));
        reserva.setSolicitanteId(solicitante.getId());
        reserva.setSolicitanteNombre(solicitante.getNombre());
        reserva.setEspacio(espacio);
        reserva.setMotivo(req.motivo().trim());
        reserva.setFechaReserva(req.fechaReserva());
        reserva.setHoraInicio(req.horaInicio());
        reserva.setHoraFin(req.horaFin());
        reserva.setEstado(EstadoReserva.PENDIENTE);
        reserva.setFechaSolicitud(LocalDateTime.now(clock).format(FECHA_HORA_SOLICITUD));
        reserva.setActividadEspecifica(req.actividadEspecifica().trim());
        reserva.setCursoGrupo(req.cursoGrupo().trim());
        reserva.setCantidadParticipantes(req.cantidadParticipantes());
        reserva.setBloqueo(false);
        repo.save(reserva);

        auditoria.registrar(solicitante.getNombre(), "Reserva Creada",
                "Reserva " + reserva.getId() + " por " + solicitante.getNombre() + " para "
                        + espacio.getDisplayName() + " (" + req.cantidadParticipantes() + " pers.)");
        return reserva;
    }

    @Transactional
    public Reserva cambiarEstado(String reservaId, CambiarEstadoReservaRequest req) {
        Reserva reserva = repo.findById(reservaId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Reserva no encontrada: " + reservaId));
        Usuario actor = usuarios.obtener(req.actorId());
        EstadoReserva anterior = reserva.getEstado();
        EstadoReserva nuevo = req.nuevoEstado();

        // Inspectoría puede aplicar cualquier transición válida;
        // el personal autorizado solo puede cancelar sus propias reservas.
        if (actor.getRol() != RolUsuario.INSPECTORIA) {
            boolean esDuenio = reserva.getSolicitanteId().equals(actor.getId());
            if (!esDuenio || nuevo != EstadoReserva.CANCELADA) {
                throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permisos para realizar este cambio de estado.");
            }
        }

        if (!anterior.transicionesPermitidas().contains(nuevo)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede cambiar una reserva de " + anterior.getDisplayName() + " a " + nuevo.getDisplayName() + ".");
        }

        String justificacion = req.justificacion() == null ? "" : req.justificacion().trim();
        if (nuevo == EstadoReserva.RECHAZADA && justificacion.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Es obligatorio ingresar una justificación para rechazar.");
        }

        reserva.setEstado(nuevo);
        reserva.setJustificacionRechazo(justificacion.isBlank() ? null : justificacion);
        repo.save(reserva);

        // Formato que lee HistorialScreen: "Estado de RES-1234 cambió de Pendiente a Aprobada. Motivo: ..."
        String detalle = "Estado de " + reservaId + " cambió de " + anterior.getDisplayName() + " a " + nuevo.getDisplayName();
        if (!justificacion.isBlank()) {
            detalle += ". Motivo: " + justificacion;
        }
        auditoria.registrar(actor.getNombre(), "Actualización", detalle);
        return reserva;
    }

    @Transactional
    public Reserva bloquear(BloqueoRequest req) {
        Usuario actor = usuarios.exigirInspectoria(req.actorId());
        TipoEspacio espacio = req.espacio();

        parsearFecha(req.fechaReserva());
        LocalTime inicio = parsearHora(req.horaInicio());
        LocalTime fin = parsearHora(req.horaFin());
        if (!fin.isAfter(inicio)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La hora de término debe ser posterior a la de inicio.");
        }
        if (hayConflicto(espacio, req.fechaReserva(), inicio, fin)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Ya existe una reserva o bloqueo para '" + espacio.getDisplayName() + "' en ese horario.");
        }

        // Se guarda como reserva "Rechazada" con la marca bloqueo = true (igual que la app)
        Reserva bloqueo = new Reserva();
        bloqueo.setId(generarId("BLOQUEO"));
        bloqueo.setSolicitanteId(actor.getId());
        bloqueo.setSolicitanteNombre("[BLOQUEO INSTITUCIONAL] " + actor.getNombre());
        bloqueo.setEspacio(espacio);
        bloqueo.setMotivo("BLOQUEO: " + req.motivo().trim());
        bloqueo.setFechaReserva(req.fechaReserva());
        bloqueo.setHoraInicio(req.horaInicio());
        bloqueo.setHoraFin(req.horaFin());
        bloqueo.setEstado(EstadoReserva.RECHAZADA);
        bloqueo.setFechaSolicitud(LocalDateTime.now(clock).format(FECHA_HORA_SOLICITUD));
        bloqueo.setActividadEspecifica("Bloqueo");
        bloqueo.setCursoGrupo("N/A");
        bloqueo.setCantidadParticipantes(0);
        bloqueo.setBloqueo(true);
        repo.save(bloqueo);

        auditoria.registrar(actor.getNombre(), "Bloqueo de Espacio",
                "Se bloqueó '" + espacio.getDisplayName() + "' para el " + req.fechaReserva()
                        + " (" + req.horaInicio() + " - " + req.horaFin() + "). Motivo: " + req.motivo().trim());
        return bloqueo;
    }

    // ---------------- auxiliares ----------------

    /** Dos franjas chocan si se solapan; solo cuentan reservas Pendientes/Aprobadas y bloqueos. */
    private boolean hayConflicto(TipoEspacio espacio, String fecha, LocalTime inicio, LocalTime fin) {
        return repo.findByEspacioAndFechaReserva(espacio, fecha).stream()
                .filter(r -> r.isBloqueo()
                        || r.getEstado() == EstadoReserva.PENDIENTE
                        || r.getEstado() == EstadoReserva.APROBADA)
                .anyMatch(r -> {
                    LocalTime rInicio = LocalTime.parse(r.getHoraInicio(), HORA);
                    LocalTime rFin = LocalTime.parse(r.getHoraFin(), HORA);
                    return inicio.isBefore(rFin) && rInicio.isBefore(fin);
                });
    }

    private LocalDate parsearFecha(String texto) {
        try {
            return LocalDate.parse(texto, FECHA);
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Formato de fecha inválido. Usa dd/MM/yyyy.");
        }
    }

    private LocalTime parsearHora(String texto) {
        try {
            return LocalTime.parse(texto, HORA);
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Formato de hora inválido. Usa HH:mm.");
        }
    }

    private String generarId(String prefijo) {
        String id;
        do {
            id = prefijo + "-" + ThreadLocalRandom.current().nextInt(1000, 10000);
        } while (repo.existsById(id));
        return id;
    }
}
