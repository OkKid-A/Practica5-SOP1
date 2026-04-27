package org.cunoc.airport.world;

// Estado visible de un avión.
public record PlaneStatus(
        int id,
        PlaneType type,
        PlaneState state,
        RunwayId assignedRunway
) {
}

