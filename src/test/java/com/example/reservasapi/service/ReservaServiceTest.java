package com.example.reservasapi.service;

import com.example.reservasapi.domain.EstadoReserva;
import com.example.reservasapi.domain.Reserva;
import com.example.reservasapi.domain.RolUsuario;
import com.example.reservasapi.domain.TipoEspacio;
import com.example.reservasapi.domain.Usuario;
import com.example.reservasapi.dto.Dtos.BloqueoRequest;
import com.example.reservasapi.dto.Dtos.CambiarEstadoReservaRequest;
import com.example.reservasapi.dto.Dtos.CrearReservaRequest;
import com.example.reservasapi.repository.ReservaRepository;
import com.example.reservasapi.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas de negocio de reservas: capacidad, horarios, anticipación, choques, transiciones y permisos. */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    /** "Ahora" fijo: 1 de diciembre de 2026, 10:00 en Santiago (UTC-3). */
    private static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-12-01T13:00:00Z"), ZoneId.of("America/Santiago"));

    @Mock private ReservaRepository reservaRepo;
    @Mock private UsuarioRepository usuarioRepo;
    @Mock private AuditoriaService auditoria;

    private ReservaService service;
    private Usuario autorizado;
    private Usuario inspector;

    @BeforeEach
    void setUp() {
        UsuarioService usuarios = new UsuarioService(usuarioRepo, new BCryptPasswordEncoder(), auditoria);
        service = new ReservaService(reservaRepo, usuarios, auditoria, RELOJ);
        autorizado = new Usuario("u1", "Juan", "juan@colegiomariapaz.cl", "hash", RolUsuario.AUTORIZADO);
        inspector = new Usuario("u2", "Inspector General", "inspector@colegiomariapaz.cl", "hash", RolUsuario.INSPECTORIA);
    }

    // ---------- crear reserva ----------

    /** Regla: la cantidad de participantes no puede superar la capacidad del espacio. */
    @Test
    void rechazaSiParticipantesSuperanLaCapacidadDelEspacio() {
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        // Laboratorio de Computación: capacidad máxima 30
        CrearReservaRequest req = solicitud(31, "03/12/2026", "09:00", "10:00");

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(reservaRepo, never()).save(any());
    }

    /** Regla: la hora de término debe ser posterior a la de inicio. */
    @Test
    void rechazaSiLaHoraDeTerminoNoEsPosteriorALaDeInicio() {
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        CrearReservaRequest req = solicitud(20, "03/12/2026", "10:00", "09:00");

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    /** Regla: la reserva debe solicitarse con al menos 24 horas de anticipación. */
    @Test
    void rechazaUnaReservaConMenosDe24HorasDeAnticipacion() {
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        // Ahora: 01/12 10:00. La reserva empieza 01/12 20:00, es decir, en 10 horas.
        CrearReservaRequest req = solicitud(20, "01/12/2026", "20:00", "21:00");

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    /** Regla: no se permite reservar un espacio que ya está reservado en ese horario. */
    @Test
    void rechazaUnChoqueDeHorarioConUnaReservaAprobada() {
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        when(reservaRepo.findByEspacioAndFechaReserva(TipoEspacio.LABORATORIO, "03/12/2026"))
                .thenReturn(List.of(existente(EstadoReserva.APROBADA, "09:30", "10:30")));

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(solicitudValida()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    /** Regla: solo cuentan como choque las reservas Pendientes/Aprobadas y los bloqueos. */
    @Test
    void unaReservaCanceladaNoBloqueaElHorario() {
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        when(reservaRepo.findByEspacioAndFechaReserva(TipoEspacio.LABORATORIO, "03/12/2026"))
                .thenReturn(List.of(existente(EstadoReserva.CANCELADA, "09:00", "10:00")));

        Reserva creada = service.crear(solicitudValida());

        assertEquals(EstadoReserva.PENDIENTE, creada.getEstado());
        verify(reservaRepo).save(creada);
        verify(auditoria).registrar(eq("Juan"), eq("Reserva Creada"), anyString());
    }

    /** Regla: la fecha debe venir en formato dd/MM/yyyy. */
    @Test
    void rechazaUnaFechaConFormatoInvalido() {
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        CrearReservaRequest req = solicitud(20, "2026-12-03", "09:00", "10:00");

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    // ---------- cambio de estado ----------

    /** Regla: el personal autorizado solo puede cancelar sus propias reservas, no aprobarlas. */
    @Test
    void personalAutorizadoNoPuedeAprobarUnaReserva() {
        Reserva pendiente = existente(EstadoReserva.PENDIENTE, "09:00", "10:00");
        pendiente.setSolicitanteId("u1");
        when(reservaRepo.findById("RES-1")).thenReturn(Optional.of(pendiente));
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        CambiarEstadoReservaRequest req = new CambiarEstadoReservaRequest("u1", EstadoReserva.APROBADA, null);

        ApiException ex = assertThrows(ApiException.class, () -> service.cambiarEstado("RES-1", req));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertEquals(EstadoReserva.PENDIENTE, pendiente.getEstado());
    }

    /** Regla: solo se permiten las transiciones de estado definidas (una Rechazada no vuelve a Aprobada). */
    @Test
    void noPermiteCambiarUnaReservaRechazadaAAprobada() {
        Reserva rechazada = existente(EstadoReserva.RECHAZADA, "09:00", "10:00");
        when(reservaRepo.findById("RES-1")).thenReturn(Optional.of(rechazada));
        when(usuarioRepo.findById("u2")).thenReturn(Optional.of(inspector));
        CambiarEstadoReservaRequest req = new CambiarEstadoReservaRequest("u2", EstadoReserva.APROBADA, null);

        ApiException ex = assertThrows(ApiException.class, () -> service.cambiarEstado("RES-1", req));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    /** Regla: rechazar una reserva exige una justificación. */
    @Test
    void rechazarUnaReservaExigeJustificacion() {
        Reserva pendiente = existente(EstadoReserva.PENDIENTE, "09:00", "10:00");
        when(reservaRepo.findById("RES-1")).thenReturn(Optional.of(pendiente));
        when(usuarioRepo.findById("u2")).thenReturn(Optional.of(inspector));
        CambiarEstadoReservaRequest req = new CambiarEstadoReservaRequest("u2", EstadoReserva.RECHAZADA, "   ");

        ApiException ex = assertThrows(ApiException.class, () -> service.cambiarEstado("RES-1", req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(EstadoReserva.PENDIENTE, pendiente.getEstado());
    }

    /** Regla: cada cambio de estado queda registrado en la auditoría con el estado anterior y el nuevo. */
    @Test
    void inspectoriaApruebaUnaReservaPendienteYLoAudita() {
        Reserva pendiente = existente(EstadoReserva.PENDIENTE, "09:00", "10:00");
        when(reservaRepo.findById("RES-1")).thenReturn(Optional.of(pendiente));
        when(usuarioRepo.findById("u2")).thenReturn(Optional.of(inspector));
        CambiarEstadoReservaRequest req = new CambiarEstadoReservaRequest("u2", EstadoReserva.APROBADA, null);

        Reserva resultado = service.cambiarEstado("RES-1", req);

        assertEquals(EstadoReserva.APROBADA, resultado.getEstado());
        verify(auditoria).registrar("Inspector General", "Actualización",
                "Estado de RES-1 cambió de Pendiente a Aprobada");
    }

    // ---------- bloqueo institucional ----------

    /** Regla: solo Inspectoría puede bloquear un espacio. */
    @Test
    void soloInspectoriaPuedeBloquearUnEspacio() {
        when(usuarioRepo.findById("u1")).thenReturn(Optional.of(autorizado));
        BloqueoRequest req = new BloqueoRequest("u1", TipoEspacio.BIBLIOTECA, "03/12/2026", "09:00", "10:00", "Mantención");

        ApiException ex = assertThrows(ApiException.class, () -> service.bloquear(req));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(reservaRepo, never()).save(any());
    }

    /** Regla: un bloqueo tampoco puede chocar con una reserva ya aprobada en ese horario. */
    @Test
    void unBloqueoNoPuedeChocarConUnaReservaAprobada() {
        when(usuarioRepo.findById("u2")).thenReturn(Optional.of(inspector));
        when(reservaRepo.findByEspacioAndFechaReserva(TipoEspacio.BIBLIOTECA, "03/12/2026"))
                .thenReturn(List.of(existente(EstadoReserva.APROBADA, "09:00", "10:00")));
        BloqueoRequest req = new BloqueoRequest("u2", TipoEspacio.BIBLIOTECA, "03/12/2026", "09:30", "10:30", "Mantención");

        ApiException ex = assertThrows(ApiException.class, () -> service.bloquear(req));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    // ---------- auxiliares ----------

    private CrearReservaRequest solicitud(int participantes, String fecha, String inicio, String fin) {
        return new CrearReservaRequest(
                "u1", TipoEspacio.LABORATORIO, "Clase práctica", fecha, inicio, fin,
                "Programación básica", "3° Básico B", participantes);
    }

    /** Solicitud válida: 3 de diciembre (más de 24 h), 09:00 a 10:00, 20 participantes. */
    private CrearReservaRequest solicitudValida() {
        return solicitud(20, "03/12/2026", "09:00", "10:00");
    }

    private Reserva existente(EstadoReserva estado, String inicio, String fin) {
        Reserva r = new Reserva();
        r.setId("RES-1");
        r.setSolicitanteId("u9");
        r.setEspacio(TipoEspacio.LABORATORIO);
        r.setFechaReserva("03/12/2026");
        r.setHoraInicio(inicio);
        r.setHoraFin(fin);
        r.setEstado(estado);
        return r;
    }
}
