package com.example.reservasapi.domain;

/** Mismos espacios y capacidades máximas que la app Android (model/Model.kt). */
public enum TipoEspacio {
    LABORATORIO("Laboratorio de Computación", 30),
    LABORATORIO_CIENCIAS("Laboratorio de Ciencias", 25),
    BIBLIOTECA("Biblioteca", 40),
    SALA_SENSORIAL("Sala Sensorial", 15),
    CIEMP("Centro de Innovación CIEMP", 20),
    SALA_REUNIONES("Sala de Reuniones / Capacitación", 12),
    HUERTO("Huerto Escolar", 35);

    private final String displayName;
    private final int capacidadMaxima;

    TipoEspacio(String displayName, int capacidadMaxima) {
        this.displayName = displayName;
        this.capacidadMaxima = capacidadMaxima;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getCapacidadMaxima() {
        return capacidadMaxima;
    }
}
