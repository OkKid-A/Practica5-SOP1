package org.cunoc;

import org.cunoc.airport.sim.Simulation;
import org.cunoc.airport.sim.SimulationConfig;
import org.cunoc.airport.sim.SimulationMode;

import java.util.Locale;
import java.util.Scanner;

public class Main {
    // Limite de aviones.
    private static final int MAX_PLANES = 10;

    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);

        System.out.println("=== Practica 5 - Aeropuerto ===");
        System.out.println();

        // Leemos los valores iniciales requeridos para la simulación
        try (Scanner sc = new Scanner(System.in)) {
            SimulationConfig config = readConfig(sc);
            // Creamos la simulación
            new Simulation(config).run();

        // Validamos los valores ingresados
        } catch (IllegalArgumentException ex) {
            System.err.println("Error: " + ex.getMessage());
            System.exit(1);
        } catch (Exception ex) {
            System.err.println("Error inesperado: " + ex.getMessage());
            ex.printStackTrace(System.err);
            System.exit(2);
        }
    }

    private static SimulationConfig readConfig(Scanner sc) {
        int total = readInt(sc, "Número total de aviones a simular", 1, MAX_PLANES);
        int ground = readInt(sc, "Cantidad de aviones en tierra", 0, total);
        int air = readInt(sc, "Cantidad de aviones en el aire", 0, total);
        if (ground + air != total) {
            throw new IllegalArgumentException("La suma tierra + aire debe ser igual al total.");
        }

        SimulationMode mode = readMode(sc);
        // Basamos los valores simulados en un número aleatorio
        long seed = java.util.concurrent.ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);
        return new SimulationConfig(total, ground, air, mode, seed);
    }

    private static SimulationMode readMode(Scanner sc) {
        while (true) {
            System.out.print("Modo (deadlock = 0; corregido = 1): ");
            String s = sc.nextLine().trim().toLowerCase(Locale.ROOT);
            if (s.equals("0")) return SimulationMode.DEADLOCK;
            if (s.equals("1")) return SimulationMode.CORREGIDO;
            System.out.println("Entrada inválida. Usa '0' o '1'.");
        }
    }

    private static int readInt(Scanner sc, String prompt, int minInclusive, int maxInclusive) {
        while (true) {
            System.out.printf("%s [%d..%d]: ", prompt, minInclusive, maxInclusive);
            String raw = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(raw);
                if (v < minInclusive || v > maxInclusive) {
                    System.out.println("Valor fuera de rango.");
                    continue;
                }
                return v;
            } catch (NumberFormatException ex) {
                System.out.println("Por favor ingrese un entero válido.");
            }
        }
    }
}