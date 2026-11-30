package gr.aueb.dmst.constructors.central.monitoring;

import gr.aueb.dmst.constructors.central.client.ElevatorClient;
import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import java.io.IOException;
import gr.aueb.dmst.constructors.common.ElevatorStatus;
import gr.aueb.dmst.constructors.common.Direction;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
/**
 * Monitors the status and availability of registered elevators.
 */
public class ElevatorMonitor {

    private final ElevatorRegistry registry;
    private final ElevatorClient client;
    private final Set<String> communicationFailures = new HashSet<>();
    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor();
    private boolean monitoringStarted = false;
    private final Object lifecycleLock = new Object();
    public ElevatorMonitor(ElevatorRegistry registry,
            ElevatorClient client) {
        this.registry = Objects.requireNonNull(registry);
        this.client = Objects.requireNonNull(client);
    }

    public ElevatorInfo retrieveStatus(ElevatorRegistration elevator)
            throws IOException, InterruptedException {
        return client.getStatus(elevator);
    }

    public void refreshStatus(ElevatorRegistration elevator)
            throws IOException, InterruptedException {

        ElevatorInfo status = retrieveStatus(elevator);
        registry.updateStatus(elevator.elevatorId(), status);
    }
    public synchronized void checkElevator(ElevatorRegistration elevator)
        throws InterruptedException {
    try {
        refreshStatus(elevator);
        if (communicationFailures.contains(elevator.elevatorId())) {
    ElevatorInfo status = registry.findById(elevator.elevatorId())
            .orElseThrow().status();

    ElevatorStatus recoveredStatus =
            status.direction() == Direction.NONE
                    ? ElevatorStatus.IDLE
                    : ElevatorStatus.MOVING;

    registry.updateAvailability(elevator.elevatorId(), recoveredStatus);
    communicationFailures.remove(elevator.elevatorId());
}
    } catch (IOException | IllegalArgumentException ex) {
        if (registry.isAvailable(elevator.elevatorId())) {
            communicationFailures.add(elevator.elevatorId());

            registry.updateAvailability(
                    elevator.elevatorId(),
                    ElevatorStatus.OUT_OF_SERVICE);
        }
    }
}
public void checkAllElevators() throws InterruptedException {
    for (ElevatorRegistration elevator : registry.getAll()) {
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("Monitoring interrupted");
        }

        checkElevator(elevator);
    }
}
public void startMonitoring(long intervalSeconds) {
    synchronized (lifecycleLock) {
        if (intervalSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Monitoring interval must be positive");
        }

        if (monitoringStarted || scheduler.isShutdown()) {
            throw new IllegalStateException(
                    "Monitoring already started or stopped");
        }

        monitoringStarted = true;

        scheduler.scheduleWithFixedDelay(() -> {
            try {
                checkAllElevators();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                scheduler.shutdown();
            }
        }, 0, intervalSeconds, TimeUnit.SECONDS);
    }
}
public void stopMonitoring() {
    synchronized (lifecycleLock) {
        scheduler.shutdownNow();
    }
}
}