package gr.aueb.dmst.constructors.elevator.api;

import gr.aueb.dmst.constructors.common.ElevatorIds;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.elevator.service.ElevatorObserver;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.concurrent.CompletableFuture;

/**
 * The elevator's connection to the central controller: registers the
 * elevator at start-up and reports every change of its state.
 */
public final class CentralClient implements ElevatorObserver, AutoCloseable {

    private final JsonSender sender;
    private final String elevatorId;

    /**
     * Creates a client.
     *
     * @param http the HTTP client to use
     * @param centralUrl the central controller's base address, e.g. {@code http://localhost:8080}
     * @param elevatorId this elevator's letter
     */
    public CentralClient(HttpClient http, URI centralUrl, String elevatorId) {
        this.elevatorId = ElevatorIds.requireValid(elevatorId);
        this.sender = new JsonSender(http, centralUrl, "central-client-" + elevatorId);
    }

    /**
     * Registers this elevator ({@code POST /api/v1/elevators}).
     *
     * @param registration the elevator's address and initial state
     * @return completes with {@code true} if the central controller accepted it
     */
    public CompletableFuture<Boolean> register(ElevatorRegistration registration) {
        return sender.send("POST", "/api/v1/elevators", registration);
    }

    /**
     * Reports the elevator's state ({@code PUT /api/v1/elevators/{id}/status}).
     *
     * @param info the current state
     * @return completes with {@code true} if the central controller accepted it
     */
    public CompletableFuture<Boolean> sendStatus(ElevatorInfo info) {
        return sender.send("PUT", "/api/v1/elevators/" + elevatorId + "/status", info);
    }

    @Override
    public void statusChanged(ElevatorInfo info) {
        sendStatus(info);
    }

    @Override
    public void close() {
        sender.close();
    }
}
