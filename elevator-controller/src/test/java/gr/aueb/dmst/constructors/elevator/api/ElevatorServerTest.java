package gr.aueb.dmst.constructors.elevator.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.Json;
import gr.aueb.dmst.constructors.elevator.hardware.sim.ConsoleDisplay;
import gr.aueb.dmst.constructors.elevator.hardware.sim.SimulatedDoor;
import gr.aueb.dmst.constructors.elevator.hardware.sim.SimulatedMotor;
import gr.aueb.dmst.constructors.elevator.model.DestinationQueue;
import gr.aueb.dmst.constructors.elevator.model.Elevator;
import gr.aueb.dmst.constructors.elevator.service.ElevatorController;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class ElevatorServerTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final String DESTINATIONS = "/api/v1/elevators/A/destinations";
    private static final String STATUS = "/api/v1/elevators/A/status";
    private static final PrintStream SILENT = new PrintStream(OutputStream.nullOutputStream());

    /** Starts a server on a free port with an elevator at floor 0 of a 10-floor building. */
    private static ElevatorServer startServer(ElevatorController controller) throws IOException {
        ElevatorServer server = new ElevatorServer(0, controller);
        server.start();
        return server;
    }

    private static ElevatorController newController() {
        return new ElevatorController(new Elevator("A", 0, 0, 9), new DestinationQueue(),
                new SimulatedMotor(Duration.ofMillis(1)), new SimulatedDoor(Duration.ofMillis(1)),
                new ConsoleDisplay(SILENT), List.of(), Clock.systemUTC());
    }

    private static HttpResponse<String> send(ElevatorServer server, String method, String path,
            String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path))
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    // A valid POST to /destinations is accepted with 202.
    @Test
    void acceptsAStop() throws Exception {
        ElevatorController controller = newController();
        ElevatorServer server = startServer(controller);
        try {
            HttpResponse<String> response = send(server, "POST", DESTINATIONS,
                    "{\"requestId\":\"r-1\",\"pickupFloor\":2,\"destinationFloor\":5}");

            assertEquals(202, response.statusCode());
            assertEquals(List.of(2), controller.snapshot().nextStops());
        } finally {
            server.stop();
        }
    }

    // GET /status returns the elevator state as JSON.
    @Test
    void reportsItsStatus() throws Exception {
        ElevatorServer server = startServer(newController());
        try {
            HttpResponse<String> response = send(server, "GET", STATUS, null);

            assertEquals(200, response.statusCode());
            assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
            ElevatorInfo info = Json.fromJson(response.body(), ElevatorInfo.class);
            assertEquals("A", info.elevatorId());
            assertEquals(0, info.currentFloor());
        } finally {
            server.stop();
        }
    }

    // Invalid JSON or floors outside the building are rejected with 400.
    @Test
    void rejectsInvalidData() throws Exception {
        ElevatorServer server = startServer(newController());
        try {
            assertEquals(400, send(server, "POST", DESTINATIONS, "{not json").statusCode());
            assertEquals(400, send(server, "POST", DESTINATIONS, "null").statusCode());
            HttpResponse<String> outside = send(server, "POST", DESTINATIONS,
                    "{\"requestId\":\"r-1\",\"pickupFloor\":2,\"destinationFloor\":50}");
            assertEquals(400, outside.statusCode());
            assertTrue(outside.body().contains("\"error\""), outside.body());
        } finally {
            server.stop();
        }
    }

    // The same request id cannot be accepted twice.
    @Test
    void rejectsARepeatedRequest() throws Exception {
        ElevatorServer server = startServer(newController());
        try {
            String body = "{\"requestId\":\"r-1\",\"pickupFloor\":2,\"destinationFloor\":5}";
            assertEquals(202, send(server, "POST", DESTINATIONS, body).statusCode());
            assertEquals(400, send(server, "POST", DESTINATIONS, body).statusCode());
        } finally {
            server.stop();
        }
    }

    // Unknown paths and wrong HTTP methods are rejected.
    @Test
    void rejectsWrongMethodsAndPaths() throws Exception {
        ElevatorServer server = startServer(newController());
        try {
            HttpResponse<String> wrongMethod = send(server, "GET", DESTINATIONS, null);
            assertEquals(405, wrongMethod.statusCode());
            assertEquals("POST", wrongMethod.headers().firstValue("Allow").orElse(""));
            assertEquals(405, send(server, "POST", STATUS, "{}").statusCode());
            assertEquals(404, send(server, "GET", STATUS + "/extra", null).statusCode());
        } finally {
            server.stop();
        }
    }
}