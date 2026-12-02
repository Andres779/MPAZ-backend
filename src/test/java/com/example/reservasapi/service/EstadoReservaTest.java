package com.example.reservasapi.service;

import com.example.reservasapi.domain.EstadoReserva;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Transiciones de estado permitidas para una reserva (regla de negocio del dominio). */
class EstadoReservaTest {

    /** Regla: una reserva Pendiente puede aprobarse, rechazarse o cancelarse. */
    @Test
    void unaReservaPendientePuedeAprobarseRechazarseOCancelarse() {
        assertEquals(
                List.of(EstadoReserva.APROBADA, EstadoReserva.RECHAZADA, EstadoReserva.CANCELADA),
                EstadoReserva.PENDIENTE.transicionesPermitidas());
    }

    /** Regla: una reserva Aprobada solo puede finalizarse o cancelarse. */
    @Test
    void unaReservaAprobadaSoloPuedeFinalizarseOCancelarse() {
        assertEquals(
                List.of(EstadoReserva.FINALIZADA, EstadoReserva.CANCELADA),
                EstadoReserva.APROBADA.transicionesPermitidas());
    }

    /** Regla: Rechazada, Finalizada y Cancelada son estados finales, sin transiciones posibles. */
    @Test
    void losEstadosFinalesNoTienenTransicionesPosibles() {
        for (EstadoReserva final_ : List.of(EstadoReserva.RECHAZADA, EstadoReserva.FINALIZADA, EstadoReserva.CANCELADA)) {
            assertTrue(final_.transicionesPermitidas().isEmpty(), "Estado final con transiciones: " + final_);
        }
    }
}
