package gr.aueb.dmst.constructors.elevator.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorEvent;
import gr.aueb.dmst.constructors.common.ElevatorEventType;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.Json;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class ClientsTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ElevatorInfo STATUS = new ElevatorInfo("A", 3, 5, Direction.UP,
            DoorStatus.CLOSED, List.of(5));

    /** One request as the fake server received it. */
    private record Received(String method, String path, String body) {
    }

    /** A fake server that records every request and answers with a fixed status. */
    private static final class FakeServer implements AutoCloseable {
        final BlockingQueue<Received> received = new LinkedBlockingQueue<>();
        final HttpServer server;

        FakeServer(int answer) throws IOException {
            server = HttpServer.create(new InetSocketAddress(0), 0);
            server.createContext("/", exchange -> {
                try (exchange) {
                    String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    received.add(new Received(exchange.getRequestMethod(),
                            exchange.getRequestURI().getPath(), body));
                    exchange.sendResponseHeaders(answer, -1);
                }
            });
            server.start();
        }

        URI url() {
            return URI.create("http://localhost:" + server.getAddress().getPort());
        }

        Received next() throws InterruptedException {
            Received request = received.poll(2, TimeUnit.SECONDS);
            if (request == null) {
                throw new AssertionError("The server received nothing");
            }
            return request;
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }

    // The elevator registers itself with the central controller at start-up.
    @Test
    void registersWithTheCentralController() throws Exception {
        try (FakeServer central = new FakeServer(201);
                CentralClient client = new CentralClient(HTTP, central.url(), "A")) {
            ElevatorRegistration registration = new ElevatorRegistration("A",
                    URI.create("http://localhost:8101"), STATUS);

            assertTrue(client.register(registration).join());

            Received request = central.next();
            assertEquals("POST", request.method());
            assertEquals("/api/v1/elevators", request.path());
            assertEquals(registration, Json.fromJson(request.body(), ElevatorRegistration.class));
        }
    }

    // Every state change is sent to the central controller.
    @Test
    void reportsStatusToTheCentralController() throws Exception {
        try (FakeServer central = new FakeServer(200);
                CentralClient client = new CentralClient(HTTP, central.url(), "A")) {
            client.statusChanged(STATUS);

            Received request = central.next();
            assertEquals("PUT", request.method());
            assertEquals("/api/v1/elevators/A/status", request.path());
            assertEquals(STATUS, Json.fromJson(request.body(), ElevatorInfo.class));
        }
    }

    // Status updates arrive in the same order as they were sent.
    @Test
    void sendsUpdatesInOrder() throws Exception {
        try (FakeServer central = new FakeServer(200);
                CentralClient client = new CentralClient(HTTP, central.url(), "A")) {
            for (int floor = 0; floor < 5; floor++) {
                client.statusChanged(new ElevatorInfo("A", floor, floor, Direction.UP,
                        DoorStatus.CLOSED, List.of()));
            }

            for (int floor = 0; floor < 5; floor++) {
                assertEquals(floor, Json.fromJson(central.next().body(), ElevatorInfo.class).currentFloor());
            }
        }
    }

    // Every event (e.g. ARRIVED) is sent to the evaluation subsystem.
    @Test
    void reportsEventsToTheEvaluation() throws Exception {
        try (FakeServer evaluation = new FakeServer(202);
                EvaluationClient client = new EvaluationClient(HTTP, evaluation.url())) {
            ElevatorEvent event = new ElevatorEvent("A", ElevatorEventType.PASSENGER_ENTERED, 3,
                    "r-1", Instant.parse("2026-11-25T10:00:00Z"));

            client.eventOccurred(event);

            Received request = evaluation.next();
            assertEquals("POST", request.method());
            assertEquals("/api/v1/events", request.path());
            assertEquals(event, Json.fromJson(request.body(), ElevatorEvent.class));
        }
    }

    // An error status from the server is reported as a failed send.
    @Test
    void anErrorAnswerIsReportedAsFailure() throws Exception {
        try (FakeServer central = new FakeServer(500);
                CentralClient client = new CentralClient(HTTP, central.url(), "A")) {
            assertFalse(client.sendStatus(STATUS).join());
        }
    }

    // A server that cannot be reached is reported as a failed send.
    @Test
    void anUnreachableServerIsReportedAsFailure() {
        try (CentralClient client = new CentralClient(HTTP, URI.create("http://localhost:1"), "A")) {
            assertFalse(client.sendStatus(STATUS).join());
        }
    }
}