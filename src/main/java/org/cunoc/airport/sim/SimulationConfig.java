package org.cunoc.airport.sim;

/**
 * Parámetros de configuración para la simulación.
 *
 * @param totalPlanes cantidad total de aviones
 * @param groundPlanes aviones inicialmente en tierra (despegue)
 * @param airPlanes aviones inicialmente en aire (aterrizaje)
 * @param mode modo de ejecución (deadlock/fixed)
 * @param seed semilla para la aleatoriedad (reproducible)
 */
public record SimulationConfig(
        int totalPlanes,
        int groundPlanes,
        int airPlanes,
        SimulationMode mode,
        long seed
) {
}

