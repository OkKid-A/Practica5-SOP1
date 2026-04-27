package org.cunoc.airport.sim;

/**
 * Modo de ejecución de la simulación.
 */
public enum SimulationMode {
    /**
     * Escenario diseñado para dejar el sistema congelado (deadlock) por orden incorrecto
     * en adquisición de monitores con synchronized.
     */
    DEADLOCK,
    /**
     * Escenario corregido: evita el deadlock aplicando un orden global de adquisición de locks.
     */
    CORREGIDO
}

