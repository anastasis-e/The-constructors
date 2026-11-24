package gr.aueb.dmst.constructors.elevator.api;

import gr.aueb.dmst.constructors.common.ElevatorEvent;
import gr.aueb.dmst.constructors.elevator.service.ElevatorObserver;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.concurrent.CompletableFuture;

/** Reports the elevator's events to the evaluation subsystem. */
public final class EvaluationClient implements ElevatorObserver, AutoCloseable {

    private final JsonSender sender;

    /**
     * Creates a client.
     *
     * @param http the HTTP client to use
     * @param evaluationUrl the evaluation subsystem's base address, e.g. {@code http://localhost:8090}
     */
    public EvaluationClient(HttpClient http, URI evaluationUrl) {
        this.sender = new JsonSender(http, evaluationUrl, "evaluation-client");
    }

    /**
     * Reports an event ({@code POST /api/v1/events}).
     *
     * @param event what happened
     * @return completes with {@code true} if the evaluation subsystem accepted it
     */
    public CompletableFuture<Boolean> sendEvent(ElevatorEvent event) {
        return sender.send("POST", "/api/v1/events", event);
    }

    @Override
    public void eventOccurred(ElevatorEvent event) {
        sendEvent(event);
    }

    @Override
    public void close() {
        sender.close();
    }
}