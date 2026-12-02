package com.example.reservasapi.domain;

public enum RolUsuario {
    AUTORIZADO("Personal Autorizado"),
    INSPECTORIA("Inspectoría");

    private final String displayName;

    RolUsuario(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
