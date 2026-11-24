
package gr.aueb.dmst.constructors.central.client;

import com.sun.net.httpserver.HttpServer;
import gr.aueb.dmst.constructors.common.DispatchRequest;
import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.Json;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests the HTTP communication between the central controller
 * and an elevator controller.
 */
class ElevatorClientTest {

    private HttpServer server;
    private ElevatorClient client;
    private ElevatorRegistration elevator;

    /**
     * Starts a local HTTP server before each test.
     * The server uses an available port to avoid conflicts.
     */
    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();

        URI baseUrl = URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort());

        elevator = new ElevatorRegistration(
                "A", baseUrl, sampleElevatorInfo());

        client = new ElevatorClient();
    }

    /**
     * Stops the local server after each test.
     */
    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendDestinationShouldSendCorrectPostRequest()
            throws Exception {

        AtomicReference<String> receivedMethod =
                new AtomicReference<>();
        AtomicReference<String> receivedBody =
                new AtomicReference<>();
        AtomicReference<String> receivedContentType =
                new AtomicReference<>();

        server.createContext(
                "/api/v1/elevators/A/destinations",
                exchange -> {
                    receivedMethod.set(
                            exchange.getRequestMethod());
                    receivedBody.set(new String(
                            exchange.getRequestBody().readAllBytes(),
                            StandardCharsets.UTF_8));
                    receivedContentType.set(
                            exchange.getRequestHeaders()
                                    .getFirst("Content-Type"));

                    respond(exchange, 202, "");
                });

        DispatchRequest request =
                new DispatchRequest("r-101", 0, 7);

        client.sendDestination(elevator, request);

        assertEquals("POST", receivedMethod.get());
        assertEquals("application/json",
                receivedContentType.get());

        DispatchRequest receivedRequest = Json.fromJson(
                receivedBody.get(), DispatchRequest.class);

        assertEquals(request, receivedRequest);
    }

    @Test
    void sendDestinationShouldThrowExceptionForUnexpectedStatus()
            throws Exception {

        server.createContext(
                "/api/v1/elevators/A/destinations",
                exchange -> respond(exchange, 500, ""));

        DispatchRequest request =
                new DispatchRequest("r-102", 1, 8);

        assertThrows(IOException.class,
                () -> client.sendDestination(elevator, request));
    }

    @Test
    void getStatusShouldReturnElevatorInformation()
            throws Exception {

        AtomicReference<String> receivedMethod =
                new AtomicReference<>();

        ElevatorInfo expected = sampleElevatorInfo();

        server.createContext(
                "/api/v1/elevators/A/status",
                exchange -> {
                    receivedMethod.set(
                            exchange.getRequestMethod());

                    respond(exchange, 200, Json.toJson(expected));
                });

        ElevatorInfo actual = client.getStatus(elevator);

        assertEquals("GET", receivedMethod.get());
        assertEquals(expected, actual);
    }

    @Test
    void getStatusShouldThrowExceptionForUnexpectedStatus()
            throws Exception {

        server.createContext(
                "/api/v1/elevators/A/status",
                exchange -> respond(exchange, 503, ""));

        assertThrows(IOException.class,
                () -> client.getStatus(elevator));
    }

    @Test
    void getStatusShouldThrowExceptionForInvalidJson()
            throws Exception {

        server.createContext(
                "/api/v1/elevators/A/status",
                exchange -> respond(exchange, 200, "{invalid json"));

        assertThrows(IllegalArgumentException.class,
                () -> client.getStatus(elevator));
    }

    @Test
    void sendDestinationShouldRejectNullArguments() {
        DispatchRequest request =
                new DispatchRequest("r-103", 0, 5);

        assertThrows(NullPointerException.class,
                () -> client.sendDestination(null, request));

        assertThrows(NullPointerException.class,
                () -> client.sendDestination(elevator, null));
    }

    @Test
    void getStatusShouldRejectNullElevator() {
        assertThrows(NullPointerException.class,
                () -> client.getStatus(null));
    }

    @Test
    void sendDestinationShouldRejectInvalidElevatorUrl() {
        ElevatorRegistration invalidElevator =
                new ElevatorRegistration(
                        "A",
                        URI.create("ftp://127.0.0.1:8101"),
                        sampleElevatorInfo());

        DispatchRequest request =
                new DispatchRequest("r-104", 0, 5);

        assertThrows(IllegalArgumentException.class,
                () -> client.sendDestination(
                        invalidElevator, request));
    }

    /**
     * Creates a valid elevator status used by the tests.
     */
    private static ElevatorInfo sampleElevatorInfo() {
        return new ElevatorInfo(
                "A",
                2,
                3,
                Direction.UP,
                DoorStatus.CLOSED,
                List.of(3, 7));
    }

    /**
     * Sends an HTTP response from the local test server.
     */
    private static void respond(
            com.sun.net.httpserver.HttpExchange exchange,
            int statusCode,
            String responseBody) throws IOException {

        byte[] responseBytes =
                responseBody.getBytes(StandardCharsets.UTF_8);

        if (!responseBody.isEmpty()) {
            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json");
            exchange.sendResponseHeaders(
                    statusCode, responseBytes.length);

            try (OutputStream output =
                         exchange.getResponseBody()) {
                output.write(responseBytes);
            }
        } else {
            exchange.sendResponseHeaders(statusCode, -1);
            exchange.close();
        }
    }
}
