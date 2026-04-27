package org.cunoc.airport.world;

// Representa una de las tres secciones de la pista
public enum RunwaySection {
    RIGHT("Derecha"),
    GENERAL("General"),
    LEFT("Izquierda");

    private final String displayName;

    RunwaySection(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}

