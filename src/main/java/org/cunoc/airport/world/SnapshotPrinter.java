package org.cunoc.airport.world;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

// Imprime eventos y el estado del sistema tras cada evento
public final class SnapshotPrinter {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    public void print(String event, String details, AirportSnapshot snapshot) {
        String now = LocalTime.now().format(TIME);
        System.out.println(now + " | " + event + " | " + details);
        System.out.println("  - " + snapshot.runway1().id().displayName() + " " + snapshot.runway1().compact());
        System.out.println("  - " + snapshot.runway2().id().displayName() + " " + snapshot.runway2().compact());

        if (snapshot.planes() != null && !snapshot.planes().isEmpty()) {
            System.out.println("  - Aviones:");
            for (PlaneStatus p : snapshot.planes()) {
                String pista = p.assignedRunway() == null ? "(sin pista)" : "(" + p.assignedRunway().displayName() + ")";
                System.out.println("      #" + p.id() + " " + tipo(p.type()) + " -> " + estado(p.state()) + " " + pista);
            }
        }
        System.out.println();
    }

    private static String tipo(PlaneType type) {
        return switch (type) {
            case TIERRA_DESPEGUE -> "TIERRA";
            case AIRE_ATERRIZAJE -> "AIRE";
        };
    }

    private static String estado(PlaneState state) {
        return switch (state) {
            case ESPERANDO -> "ESPERANDO";
            case RESERVADO_ETAPA1 -> "ETAPA 1";
            case PREPARANDO -> "PREPARANDO";
            case RESERVADO_ETAPA2 -> "ETAPA 2";
            case DESPEGANDO -> "DESPEGANDO";
            case ATERRIZANDO -> "ATERRIZANDO";
            case FINALIZADO -> "FINALIZADO";
        };
    }
}

