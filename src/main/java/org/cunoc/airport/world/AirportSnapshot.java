package org.cunoc.airport.world;

/**
 * Snapshot inmutable del estado del aeropuerto, para imprimir tras cada evento.
 */
public record AirportSnapshot(
        RunwaySnapshot runway1,
        RunwaySnapshot runway2,
        java.util.List<PlaneStatus> planes
) {
}

