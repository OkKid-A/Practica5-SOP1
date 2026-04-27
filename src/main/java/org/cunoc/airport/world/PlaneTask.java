package org.cunoc.airport.world;

import org.cunoc.airport.sim.SimulationMode;

import java.util.Random;
import java.util.concurrent.CountDownLatch;

// Lógica de cada avión (un hilo por avión).
public final class PlaneTask implements Runnable {
    private final int id;
    private final PlaneType type;
    private final Airport airport;
    private final Random random;
    private final SimulationMode mode;

    private final boolean forcedDeadlockActor;

    private final CountDownLatch bothHaveFirstLock;
    private final CountDownLatch startSecondLockAttempt;

    private PlaneTask(
            int id,
            PlaneType type,
            Airport airport,
            Random random,
            SimulationMode mode,
            boolean forcedDeadlockActor,
            CountDownLatch bothHaveFirstLock,
            CountDownLatch startSecondLockAttempt
    ) {
        this.id = id;
        this.type = type;
        this.airport = airport;
        this.random = random;
        this.mode = mode;
        this.forcedDeadlockActor = forcedDeadlockActor;
        this.bothHaveFirstLock = bothHaveFirstLock;
        this.startSecondLockAttempt = startSecondLockAttempt;
    }

    public static PlaneTask groundPlane(int id, Airport airport, Random random, SimulationMode mode,
                                        boolean forced, CountDownLatch bothHaveFirstLock, CountDownLatch startSecondLockAttempt) {
        return new PlaneTask(id, PlaneType.TIERRA_DESPEGUE, airport, random, mode, forced, bothHaveFirstLock, startSecondLockAttempt);
    }

    public static PlaneTask airPlane(int id, Airport airport, Random random, SimulationMode mode,
                                     boolean forced, CountDownLatch bothHaveFirstLock, CountDownLatch startSecondLockAttempt) {
        return new PlaneTask(id, PlaneType.AIRE_ATERRIZAJE, airport, random, mode, forced, bothHaveFirstLock, startSecondLockAttempt);
    }

    // Avión preparado para forzar el deadlock: despega tomando locks en orden: R2 luego R1.
    public static PlaneTask forcedDeadlockTakeoff(int id, Airport airport, Random random, SimulationMode mode,
                                                  CountDownLatch bothHaveFirstLock, CountDownLatch startSecondLockAttempt) {
        return new PlaneTask(id, PlaneType.TIERRA_DESPEGUE, airport, random, mode, true, bothHaveFirstLock, startSecondLockAttempt);
    }

    // Avión preparado para forzar el deadlock: aterriza tomando locks en orden: R1 luego R2.
    public static PlaneTask forcedDeadlockLanding(int id, Airport airport, Random random, SimulationMode mode,
                                                  CountDownLatch bothHaveFirstLock, CountDownLatch startSecondLockAttempt) {
        return new PlaneTask(id, PlaneType.AIRE_ATERRIZAJE, airport, random, mode, true, bothHaveFirstLock, startSecondLockAttempt);
    }

    @Override
    public void run() {
        try {
            airport.registerPlane(id, type);
            if (forcedDeadlockActor) {
                runForcedDeadlockPath();
                return;
            }

            if (type == PlaneType.TIERRA_DESPEGUE) {
                runTakeoff();
            } else {
                runLanding();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            airport.printEvent("INTERRUPT", "Avión " + id + " interrumpido");
        } catch (Exception ex) {
            airport.printEvent("ERROR", "Avión " + id + " falló: " + ex.getMessage());
        }
    }

    // Acciones para llevar a cabo un despegue completo
    private void runTakeoff() throws InterruptedException {
        airport.updatePlane(id, PlaneState.ESPERANDO, null);
        airport.printEvent("INICIO", "Avión " + id + " en tierra inicia proceso de despegue");

        Runway runway = airport.reserveTakeoffStage1(id, random);
        airport.updatePlane(id, PlaneState.PREPARANDO, runway.id());
        sleepRandom("PREP", "Avión " + id + " se prepara para despegar", 150, 400);

        airport.reserveTakeoffStage2(id, runway);
        airport.updatePlane(id, PlaneState.DESPEGANDO, runway.id());
        sleepRandom("DESPEGUE", "Avión " + id + " despega", 150, 300);

        airport.releaseAll(id, runway);
        airport.printEvent("COMPLETADO", "Avión " + id + " está en el aire (despegue completo)");
    }

    // Acciones para llevar a cabo un aterrizaje completo
    private void runLanding() throws InterruptedException {
        airport.updatePlane(id, PlaneState.ESPERANDO, null);
        airport.printEvent("INICIO", "Avión " + id + " en el aire inicia aproximación (aterrizaje)");

        Runway runway = airport.reserveLandingAllSections(id, random);
        airport.updatePlane(id, PlaneState.ATERRIZANDO, runway.id());
        sleepRandom("TIERRA", "Avión " + id + " aterriza", 150, 350);

        airport.releaseAll(id, runway);
        airport.printEvent("RELEASE", "Avión " + id + " llegó a tierra (aterrizaje completo)");
    }

    // Secuencia de eventos para forzar el deadlock
    private void runForcedDeadlockPath() {
        Runway first;
        Runway second;
        String label;

        if (type == PlaneType.TIERRA_DESPEGUE) {
            // Orden inverso: R2 -> R1
            first = airport.runway2();
            second = airport.runway1();
            label = "FORZADO-DESPEGUE";
        } else {
            // Orden normal: R1 -> R2
            first = airport.runway1();
            second = airport.runway2();
            label = "FORZADO-ATERRIZAJE";
        }

        airport.printEvent("INICIO", "Avión " + id + " inicia camino forzado " + label + " (intenta tomar 2 pistas)");

        airport.reserveBothRunways(
                id,
                mode,
                first,
                second,
                () -> {
                    airport.printEvent("LOCK", "Avión " + id + " obtuvo primer lock: " + first.id().displayName());
                    if (mode == SimulationMode.DEADLOCK) {
                        // Solo en DEADLOCK sincronizamos ambos hilos para que intenten el segundo lock a la vez.
                        bothHaveFirstLock.countDown();
                        if (bothHaveFirstLock.getCount() == 0) {
                            startSecondLockAttempt.countDown();
                        }
                    }
                },
                () -> {
                    if (mode == SimulationMode.DEADLOCK) {
                        try {
                            startSecondLockAttempt.await();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    airport.printEvent("LOCK", "Avión " + id + " intenta segundo lock: " + second.id().displayName());
                },
                () -> {
                    try {
                        Thread.sleep(200L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
        );

        airport.printEvent("FIN_FORZADO", "Avión " + id + " terminó camino forzado " + label);
    }

    private void sleepRandom(String event, String details, int minMs, int maxMs) throws InterruptedException {
        int time = minMs + random.nextInt(Math.max(1, (maxMs - minMs) + 1));
        airport.printEvent(event, details + " (" + time + " ms)");
        Thread.sleep(time);
    }
}



