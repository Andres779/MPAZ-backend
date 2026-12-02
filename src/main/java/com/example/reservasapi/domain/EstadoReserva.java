package com.example.reservasapi.domain;

import java.util.List;

public enum EstadoReserva {
    PENDIENTE("Pendiente"),
    APROBADA("Aprobada"),
    RECHAZADA("Rechazada"),
    FINALIZADA("Finalizada"),
    CANCELADA("Cancelada");

    private final String displayName;

    EstadoReserva(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Transiciones válidas (igual que la app):
     * Pendiente -> Aprobada, Rechazada, Cancelada
     * Aprobada  -> Finalizada, Cancelada
     * Rechazada / Finalizada / Cancelada -> ninguna (estados finales)
     */
    public List<EstadoReserva> transicionesPermitidas() {
        return switch (this) {
            case PENDIENTE -> List.of(APROBADA, RECHAZADA, CANCELADA);
            case APROBADA -> List.of(FINALIZADA, CANCELADA);
            default -> List.of();
        };
    }
}
