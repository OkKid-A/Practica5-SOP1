package org.cunoc.airport.world;

// Identificador de cada pista.
public enum RunwayId {
    /** Pista 1: Norte–Sur. */
    R1_NORTH_SOUTH(1, "Pista 1 (Norte–Sur)"),
    /** Pista 2: Este–Oeste. */
    R2_EAST_WEST(2, "Pista 2 (Este–Oeste)");

    private final int rank;
    private final String displayName;

    RunwayId(int rank, String displayName) {
        this.rank = rank;
        this.displayName = displayName;
    }

    /**
     * Rank global usado para ordenar adquisición de locks en el modo CORREGIDO.
     */
    public int rank() {
        return rank;
    }

    public String displayName() {
        return displayName;
    }
}

