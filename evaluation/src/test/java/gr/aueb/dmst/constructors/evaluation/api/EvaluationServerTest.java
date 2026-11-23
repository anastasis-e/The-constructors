package gr.aueb.dmst.constructors.evaluation.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import gr.aueb.dmst.constructors.common.ElevatorEvent;
import gr.aueb.dmst.constructors.common.ElevatorEventType;
import gr.aueb.dmst.constructors.common.Json;
import java.time.Instant;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EvaluationServerTest {

    private static final int TEST_PORT = 8084;
    private static final String EVENTS_URL =
            "http://localhost:" + TEST_PORT + "/api/v1/events";

    private EvaluationServer server;
    private HttpClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new EvaluationServer(TEST_PORT);
        server.start();
        client = HttpClient.newHttpClient();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void postValidEventReturnsOkAndStoresEvent()
            throws IOException, InterruptedException {
    
        ElevatorEvent event = new ElevatorEvent("A", ElevatorEventType.ARRIVED, 3, null, Instant.parse("2026-11-25T10:15:30Z"));
        String jsonBody = Json.toJson(event);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(EVENTS_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        jsonBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = client.send(
                request, HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8));

        assertEquals(200, response.statusCode());
        assertEquals("OK", response.body());
        assertFalse(server.getEvents().isEmpty());
        assertEquals(1, server.getEvents().size());
        assertTrue(server.getEvents().contains(event));
    }

    @Test
    void getRequestReturnsMethodNotAllowed()
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(EVENTS_URL))
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request, HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8));

        assertEquals(405, response.statusCode());
        assertTrue(server.getEvents().isEmpty());
    }

    @Test
    void postInvalidJsonReturnsBadRequest()
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(EVENTS_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{invalid-json", StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = client.send(
                request, HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8));

        assertEquals(400, response.statusCode());
        assertTrue(server.getEvents().isEmpty());
    }
    
    @Test
    void stopWithoutStartDoesNothing() {
        EvaluationServer server = new EvaluationServer(TEST_PORT);
        assertDoesNotThrow(server::stop);
    }
}