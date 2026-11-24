package gr.aueb.dmst.constructors.central.monitoring;

import gr.aueb.dmst.constructors.central.client.ElevatorClient;
import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;

import java.util.Objects;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import java.io.IOException;
import gr.aueb.dmst.constructors.common.ElevatorStatus;
/**
 * Monitors the status and availability of registered elevators.
 */
public class ElevatorMonitor {

    private final ElevatorRegistry registry;
    private final ElevatorClient client;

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
    public void checkElevator(ElevatorRegistration elevator)
        throws InterruptedException {
    try {
        refreshStatus(elevator);
    } catch (IOException | IllegalArgumentException ex) {
        registry.updateAvailability(
                elevator.elevatorId(),
                ElevatorStatus.OUT_OF_SERVICE);
    }
}
}