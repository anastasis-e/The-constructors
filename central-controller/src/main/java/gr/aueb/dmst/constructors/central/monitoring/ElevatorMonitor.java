package gr.aueb.dmst.constructors.central.monitoring;

import gr.aueb.dmst.constructors.central.client.ElevatorClient;
import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;

import java.util.Objects;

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
}