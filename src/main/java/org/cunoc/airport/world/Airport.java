package org.cunoc.airport.world;

import org.cunoc.airport.sim.SimulationMode;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Objeto del aeropuerto encargado de controlar las pistas
public final class Airport {
    private final Runway r1;
    private final Runway r2;
    private final SnapshotPrinter printer;
    private final Object planesLock = new Object();
    private final Map<Integer, PlaneStatus> planes = new HashMap<>();
    private final Object printLock = new Object();
    private final Object eventLock = new Object();

    public Airport(Runway r1, Runway r2, SnapshotPrinter printer) {
        this.r1 = r1;
        this.r2 = r2;
        this.printer = printer;
    }

    /** Registra un avión al inicio de la simulación. */
    public void registerPlane(int planeId, PlaneType type) {
        synchronized (planesLock) {
            planes.put(planeId, new PlaneStatus(planeId, type, PlaneState.ESPERANDO, null));
        }
        printEvent("REGISTER", "Avión " + planeId + " registrado (" + type + ")");
    }

    /** Actualiza el estado de un avión. */
    public void updatePlane(int planeId, PlaneState state, RunwayId assignedRunway) {
        synchronized (planesLock) {
            PlaneStatus prev = planes.get(planeId);
            PlaneType type = prev != null ? prev.type() : PlaneType.TIERRA_DESPEGUE;
            planes.put(planeId, new PlaneStatus(planeId, type, state, assignedRunway));
        }
    }

    public Runway runway1() {
        return r1;
    }

    public Runway runway2() {
        return r2;
    }

    // Función encargada de detectar los cambios e imprimir lo que encuentra
    public void printEvent(String event, String details) {
        AirportSnapshot snapshot = snapshotUnsafe();
        synchronized (printLock) {
            printer.print(event, details, snapshot);
        }
    }

    // Funcion para reservar las pistas cuando un avión quiere despegar
    public Runway reserveTakeoffStage1(int planeId, Random random) throws InterruptedException {
        for (;;) {
            Runway a = random.nextBoolean() ? r1 : r2;
            Runway b = (a == r1) ? r2 : r1;

            Runway got = tryReserveStage1On(planeId, a);
            if (got != null) return got;

            got = tryReserveStage1On(planeId, b);
            if (got != null) return got;

            synchronized (eventLock) {
                printEvent("ESPERANDO", "Avión " + planeId + " espera pista para etapa 1 (despegue)");
            }
            Thread.sleep(50L);
        }
    }

    // Funcion para reservar las pistas cuando un avión quiere aterrizar, a diferencia de la anterior es una sola etapa
    private Runway tryReserveStage1On(int planeId, Runway runway) {
        synchronized (eventLock) {
            boolean reserved;
            synchronized (runway.monitor()) {
                if (runway.ownerUnsafe(RunwaySection.RIGHT) != null) return null;
                runway.setOwnerUnsafe(RunwaySection.RIGHT, planeId);
                runway.setStage1PlaneIdUnsafe(planeId);
                updatePlane(planeId, PlaneState.RESERVADO_ETAPA1, runway.id());
                reserved = true;
            }
            if (reserved) {
                printEvent("RESERVA", "Avión " + planeId + " reserva " + runway.id().displayName() + " sección " + RunwaySection.RIGHT.displayName() + " (etapa 1)");
                return runway;
            }
            return null;
        }
    }

    // Reserva el resto de la pista cuando un avión está despegando
    public void reserveTakeoffStage2(int planeId, Runway runway) {
        synchronized (eventLock) {
            synchronized (runway.monitor()) {
                runway.setOwnerUnsafe(RunwaySection.GENERAL, planeId);
                runway.setOwnerUnsafe(RunwaySection.LEFT, planeId);
                runway.setStage1PlaneIdUnsafe(null);
                updatePlane(planeId, PlaneState.RESERVADO_ETAPA2, runway.id());
            }
            printEvent("RESERVE", "Avión " + planeId + " reserva secciones restantes (etapa 2) en " + runway.id().displayName());
        }
    }

    // Libera la pista tras finalizar una acción
    public void releaseAll(int planeId, Runway runway) {
        synchronized (runway.monitor()) {
            for (RunwaySection s : RunwaySection.values()) {
                if (Integer.valueOf(planeId).equals(runway.ownerUnsafe(s))) {
                    runway.setOwnerUnsafe(s, null);
                }
            }
            if (Integer.valueOf(planeId).equals(runway.stage1PlaneIdUnsafe())) {
                runway.setStage1PlaneIdUnsafe(null);
            }
            updatePlane(planeId, PlaneState.FINALIZADO, runway.id());
        }
    }

    // Reserva toda la pista en lugar de una sola sección
    public Runway reserveLandingAllSections(int planeId, Random random) throws InterruptedException {
        for (;;) {
            Runway a = random.nextBoolean() ? r1 : r2;
            Runway b = (a == r1) ? r2 : r1;

            Runway got = tryReserveLandingOn(planeId, a);
            if (got != null) return got;
            got = tryReserveLandingOn(planeId, b);
            if (got != null) return got;

            synchronized (eventLock) {
                printEvent("ESPERANDO", "Avión " + planeId + " espera pista para aterrizaje");
            }
            Thread.sleep(50L);
        }
    }

    private Runway tryReserveLandingOn(int planeId, Runway runway) {
        synchronized (eventLock) {
            boolean reserved;
            synchronized (runway.monitor()) {
                if (runway.stage1PlaneIdUnsafe() != null) return null;
                for (RunwaySection s : RunwaySection.values()) {
                    if (runway.ownerUnsafe(s) != null) return null;
                }
                for (RunwaySection s : RunwaySection.values()) {
                    runway.setOwnerUnsafe(s, planeId);
                }
                runway.setStage1PlaneIdUnsafe(null);
                updatePlane(planeId, PlaneState.ATERRIZANDO, runway.id());
                reserved = true;
            }

            if (reserved) {
                printEvent("RESERVE", "Avión " + planeId + " reserva TODA la pista para aterrizaje en " + runway.id().displayName());
                return runway;
            }
            return null;
        }
    }

    // Operación forzada en la que un avión reserva ambas pistas para mostrar el deadlock
    public void reserveBothRunways(int planeId, SimulationMode mode, Runway first, Runway second, Runnable afterFirstLock, Runnable betweenLocks, Runnable criticalSection) {
        if (mode == SimulationMode.DEADLOCK) {
            synchronized (first.monitor()) {
                afterFirstLock.run();
                betweenLocks.run();
                synchronized (second.monitor()) {
                    criticalSection.run();
                }
            }
            return;
        }

        List<Runway> ordered = List.of(first, second).stream()
                .sorted(Comparator.comparingInt(r -> r.id().rank()))
                .toList();
        Runway a = ordered.get(0);
        Runway b = ordered.get(1);

        synchronized (a.monitor()) {
            if (a == first) {
                afterFirstLock.run();
            }
            betweenLocks.run();
            synchronized (b.monitor()) {
                criticalSection.run();
            }
        }
    }

    private AirportSnapshot snapshotUnsafe() {
        // Notifica el estado actual de un avión
        java.util.List<PlaneStatus> planeList;
        synchronized (planesLock) {
            planeList = planes.values().stream()
                    .sorted(java.util.Comparator.comparingInt(PlaneStatus::id))
                    .toList();
        }
        RunwaySnapshot s1;
        RunwaySnapshot s2;
        // Tomar locks siempre en orden global para evitar deadlocks al armar snapshots.
        Object first = r1.monitor();
        Object second = r2.monitor();
        synchronized (first) {
            synchronized (second) {
                s1 = runwaySnapshotUnsafe(r1);
                s2 = runwaySnapshotUnsafe(r2);
            }
        }

        return new AirportSnapshot(s1, s2, planeList);
    }

    // Guarda el estado de la pista permitiendo imprimir antes de entrar al deadlock
    private RunwaySnapshot runwaySnapshotUnsafe(Runway r) {
        return new RunwaySnapshot(
                r.id(),
                r.stage1PlaneIdUnsafe(),
                r.ownerUnsafe(RunwaySection.RIGHT),
                r.ownerUnsafe(RunwaySection.GENERAL),
                r.ownerUnsafe(RunwaySection.LEFT)
        );
    }
}

