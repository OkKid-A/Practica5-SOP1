package org.cunoc.airport.sim;

import org.cunoc.airport.world.Airport;
import org.cunoc.airport.world.PlaneTask;
import org.cunoc.airport.world.Runway;
import org.cunoc.airport.world.RunwayId;
import org.cunoc.airport.world.SnapshotPrinter;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Objeto principal encargado de la simulación: crea el aeropuerto, los aviones (hilos) y los lanza.
// También monitorea la ejecución para detectar posibles deadlocks.
public final class Simulation {
    private final SimulationConfig config;

    public Simulation(SimulationConfig config) {
        this.config = config;
    }

    public void run() throws InterruptedException {
        Random random = new Random(config.seed());
        Runway r1 = new Runway(RunwayId.R1_NORTH_SOUTH);
        Runway r2 = new Runway(RunwayId.R2_EAST_WEST);

        Airport airport = new Airport(r1, r2, new SnapshotPrinter());

        // Creamos dos hilos para tener concurrencia.
        CountDownLatch bothHaveFirstLock = new CountDownLatch(2);
        CountDownLatch startSecondLockAttempt = new CountDownLatch(1);

        List<Thread> threads = new ArrayList<>();

        int total = config.totalPlanes();
        int ground = config.groundPlanes();
        int air = config.airPlanes();

        airport.printEvent("CONFIG",
                "total=" + total + ", tierra=" + ground + ", aire=" + air + ", mode=" + config.mode() + ", seed=" + config.seed());

        // Hilos encargados de las acciones en tierra y aire
        int id = 1;
        for (int i = 0; i < ground; i++, id++) {
            PlaneTask task = PlaneTask.groundPlane(id, airport, random, config.mode(), false, bothHaveFirstLock, startSecondLockAttempt);
            threads.add(new Thread(task, "Plane-GROUND-" + id));
        }
        for (int i = 0; i < air; i++, id++) {
            PlaneTask task = PlaneTask.airPlane(id, airport, random, config.mode(), false, bothHaveFirstLock, startSecondLockAttempt);
            threads.add(new Thread(task, "Plane-AIR-" + id));
        }

        // 2 aviones "forzados": se agregan únicamente en modo DEADLOCK para congelar el sistema
        // de forma reproducible (uno toma R2->R1 y otro R1->R2).
        if (config.mode() == SimulationMode.DEADLOCK) {
            PlaneTask forced1 = PlaneTask.forcedDeadlockTakeoff(total + 1, airport, random, config.mode(), bothHaveFirstLock, startSecondLockAttempt);
            PlaneTask forced2 = PlaneTask.forcedDeadlockLanding(total + 2, airport, random, config.mode(), bothHaveFirstLock, startSecondLockAttempt);
            threads.add(new Thread(forced1, "Avion-FORZADO-DESPEGUE"));
            threads.add(new Thread(forced2, "Avion-FORZADO-ATERRIZAJE"));
        }

        Instant start = Instant.now();
        for (Thread t : threads) t.start();

        // Monitor: si hay deadlock, espera, lo detecta y lo imprime.
        boolean finished = waitAll(threads, Duration.ofSeconds(10));
        if (!finished) {
            airport.printEvent("MONITOR", "Tiempo de espera agotado. Posible deadlock. Intentando diagnosticar...");
            printDeadlockDiagnostics();

            return;
        }

        Duration elapsed = Duration.between(start, Instant.now());
        airport.printEvent("FIN", "Simulación finalizada en " + elapsed.toMillis() + " ms");
    }

    private static boolean waitAll(List<Thread> threads, Duration timeout) throws InterruptedException {
        long deadlineNanos = System.nanoTime() + timeout.toNanos();
        for (Thread t : threads) {
            long remaining = deadlineNanos - System.nanoTime();
            if (remaining <= 0) return false;
            t.join(TimeUnit.NANOSECONDS.toMillis(remaining));
        }
        for (Thread t : threads) {
            if (t.isAlive()) return false;
        }
        return true;
    }

    /**
     * Diagnóstico de deadlock usando ThreadMXBean.
     */
    private static void printDeadlockDiagnostics() {
        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        long[] ids = bean.findDeadlockedThreads();
        if (ids == null || ids.length == 0) {
            System.err.println("No se detectó deadlock por ThreadMXBean (puede ser starvation u otro bloqueo)." );
            return;
        }
        ThreadInfo[] infos = bean.getThreadInfo(ids, true, true);
        System.err.println("\n=== DEADLOCK DETECTADO ===");
        for (ThreadInfo info : infos) {
            System.err.println(info);
        }
        System.err.println("=========================\n");
    }
}

