
package gr.aueb.dmst.constructors.central;

import gr.aueb.dmst.constructors.central.client.ElevatorClient;
import gr.aueb.dmst.constructors.central.config.CentralConfig;
import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;
import gr.aueb.dmst.constructors.central.strategy.DispatchDecision;
import gr.aueb.dmst.constructors.central.strategy.DispatchStrategy;
import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DispatchRequest;
import gr.aueb.dmst.constructors.common.DispatchResponse;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorRequest;
import gr.aueb.dmst.constructors.common.Json;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests the HTTP endpoints exposed by the CentralServer.
 *
 * <p>These tests use a real local HTTP server and send actual HTTP requests.
 * The dispatch strategy and elevator client are mocked so that the tests
 * can focus on the server's request handling and responses.
 */
class CentralServerTest {

    private static final int FLOORS = 10;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private ElevatorRegistry registry;
    private DispatchStrategy strategy;
    private ElevatorClient elevatorClient;
    private CentralServer server;
    private String baseUrl;

    /**
     * Starts a local CentralServer before each test.
     *
     * <p>A free port is selected to avoid conflicts with other applications
     * or tests running on the same machine.
     */
    @BeforeEach
    void setUp() throws Exception {
        int port;

        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }

        registry = new ElevatorRegistry();
        strategy = mock(DispatchStrategy.class);
        elevatorClient = mock(ElevatorClient.class);

        CentralController controller =
                new CentralController(registry, strategy);

        CentralConfig config =
                new CentralConfig(port, 2, FLOORS, "smart");

        server = new CentralServer(
                config,
                controller,
                registry,
                elevatorClient);

        baseUrl = "http://localhost:" + port;

        server.start();
    }

    /**
     * Stops the local HTTP server after each test.
     */
    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    /**
     * Verifies that a valid dispatch request receives a successful response.
     *
     * <p>The response must contain the request ID, assigned elevator
     * and estimated arrival time returned by the dispatch strategy.
     */
    @Test
    void dispatchReturnsSuccessfulResponse() throws Exception {
        ElevatorRegistration elevator = createElevator("A", 0);
        registry.register(elevator);

        ElevatorRequest request = new ElevatorRequest(0, 5);
        DispatchDecision decision = new DispatchDecision(elevator, 15);

        when(strategy.selectElevator(
                any(ElevatorRequest.class), anyList()))
                .thenReturn(Optional.of(decision));

        HttpResponse<String> response = post(
                "/api/v1/dispatch",
                Json.toJson(request));

        assertEquals(200, response.statusCode());

        DispatchResponse dispatchResponse =
                Json.fromJson(response.body(), DispatchResponse.class);

        assertEquals("A", dispatchResponse.assignedElevator());
        assertEquals(15, dispatchResponse.estimatedArrivalSeconds());
        assertNotNull(dispatchResponse.requestId());
        assertFalse(dispatchResponse.requestId().isBlank());

        // The selected elevator must receive the passenger's destination.
        verify(elevatorClient).sendDestination(
                eq(elevator),
                argThat(dispatchRequest ->
                        dispatchRequest.pickupFloor() == 0
                        && dispatchRequest.destinationFloor() == 5));
    }

    /**
     * Verifies that an invalid JSON body is rejected.
     */
    @Test
    void dispatchRejectsInvalidJson() throws Exception {
        HttpResponse<String> response = post(
                "/api/v1/dispatch",
                "{invalid-json}");

        assertEquals(400, response.statusCode());

        // Invalid requests must not reach the dispatch strategy.
        verifyNoInteractions(strategy);
    }

    /**
     * Verifies that a passenger request containing an invalid floor
     * is rejected before an elevator is selected.
     */
    @Test
    void dispatchRejectsFloorOutsideConfiguredRange() throws Exception {
        String requestBody =
                "{\"sourceFloor\":0,\"destinationFloor\":10}";

        HttpResponse<String> response = post(
                "/api/v1/dispatch",
                requestBody);

        assertEquals(400, response.statusCode());

        verifyNoInteractions(strategy);
        verifyNoInteractions(elevatorClient);
    }

    /**
     * Verifies that the server returns 503 when no elevator
     * can be selected for a valid passenger request.
     */
    @Test
    void dispatchReturnsServiceUnavailableWhenNoElevatorIsAvailable()
            throws Exception {

        when(strategy.selectElevator(
                any(ElevatorRequest.class), anyList()))
                .thenReturn(Optional.empty());

        HttpResponse<String> response = post(
                "/api/v1/dispatch",
                Json.toJson(new ElevatorRequest(0, 5)));

        assertEquals(503, response.statusCode());

        verifyNoInteractions(elevatorClient);
    }

    /**
     * Verifies that a communication failure with the selected elevator
     * results in a 503 response.
     */
    @Test
    void dispatchReturnsServiceUnavailableWhenElevatorCommunicationFails()
            throws Exception {

        ElevatorRegistration elevator = createElevator("A", 0);
        registry.register(elevator);

        DispatchDecision decision = new DispatchDecision(elevator, 15);

        when(strategy.selectElevator(
                any(ElevatorRequest.class), anyList()))
                .thenReturn(Optional.of(decision));

        doThrow(new IOException("Connection failed"))
                .when(elevatorClient)
                .sendDestination(
                        eq(elevator),
                        any(DispatchRequest.class));

        HttpResponse<String> response = post(
                "/api/v1/dispatch",
                Json.toJson(new ElevatorRequest(0, 5)));

        assertEquals(503, response.statusCode());

        verify(elevatorClient).sendDestination(
                eq(elevator),
                any(DispatchRequest.class));
    }

    /**
     * Verifies that the dispatch endpoint rejects HTTP methods
     * other than POST.
     */
    @Test
    void dispatchRejectsGetMethod() throws Exception {
        HttpResponse<String> response = get("/api/v1/dispatch");

        assertEquals(405, response.statusCode());
    }

    /**
     * Verifies that a valid elevator registration is accepted
     * and stored in the elevator registry.
     */
    @Test
    void registrationStoresElevatorAndReturnsCreated() throws Exception {
        ElevatorRegistration elevator = createElevator("A", 0);

        HttpResponse<String> response = post(
                "/api/v1/elevators",
                Json.toJson(elevator));

        assertEquals(201, response.statusCode());
        assertTrue(registry.findById("A").isPresent());
    }

    /**
     * Verifies that the server rejects a new elevator registration
     * when the configured maximum number of elevators is reached.
     */
    @Test
    void registrationRejectsElevatorWhenMaximumCapacityIsReached()
            throws Exception {

        registry.register(createElevator("A", 0));
        registry.register(createElevator("B", 2));

        ElevatorRegistration thirdElevator = createElevator("C", 4);

        HttpResponse<String> response = post(
                "/api/v1/elevators",
                Json.toJson(thirdElevator));

        assertEquals(400, response.statusCode());
        assertTrue(registry.findById("C").isEmpty());
    }

    /**
     * Verifies that an existing elevator can update its registration
     * even when the configured maximum capacity has been reached.
     */
    @Test
    void registrationUpdatesExistingElevatorWhenCapacityIsReached()
            throws Exception {

        registry.register(createElevator("A", 0));
        registry.register(createElevator("B", 2));

        ElevatorRegistration updatedElevator =
                createElevator("A", 1);

        HttpResponse<String> response = post(
                "/api/v1/elevators",
                Json.toJson(updatedElevator));

        assertEquals(201, response.statusCode());

        ElevatorRegistration storedElevator =
                registry.findById("A").orElseThrow();

        assertEquals(
                1,
                storedElevator.status().currentFloor());

        assertEquals(2, registry.getAll().size());
    }

    /**
     * Verifies that an elevator registration using a non-HTTP URL
     * is rejected.
     */
    @Test
    void registrationRejectsInvalidElevatorUrl() throws Exception {
        ElevatorInfo info = createElevatorInfo("A", 0);

        ElevatorRegistration elevator = new ElevatorRegistration(
                "A",
                URI.create("file:///tmp/elevator"),
                info);

        HttpResponse<String> response = post(
                "/api/v1/elevators",
                Json.toJson(elevator));

        assertEquals(400, response.statusCode());
        assertTrue(registry.findById("A").isEmpty());
    }

    /**
     * Verifies that an elevator reporting a floor outside the
     * configured range cannot register.
     */
    @Test
    void registrationRejectsElevatorWithInvalidCurrentFloor()
            throws Exception {

        ElevatorInfo info = createElevatorInfo("A", FLOORS);

        ElevatorRegistration elevator = new ElevatorRegistration(
                "A",
                URI.create("http://localhost:8101"),
                info);

        HttpResponse<String> response = post(
                "/api/v1/elevators",
                Json.toJson(elevator));

        assertEquals(400, response.statusCode());
        assertTrue(registry.findById("A").isEmpty());
    }

    /**
     * Verifies that the system overview returns the configured
     * number of floors and the registered elevators.
     */
    @Test
    void overviewReturnsRegisteredElevators() throws Exception {
        registry.register(createElevator("A", 0));
        registry.register(createElevator("B", 3));

        HttpResponse<String> response = get(
                "/api/v1/system/overview");

        assertEquals(200, response.statusCode());

        String body = response.body();

        assertTrue(body.contains("\"floors\":" + FLOORS));
        assertTrue(body.contains("\"elevatorId\":\"A\""));
        assertTrue(body.contains("\"elevatorId\":\"B\""));
    }

    /**
     * Verifies that the overview endpoint rejects HTTP methods
     * other than GET.
     */
    @Test
    void overviewRejectsPostMethod() throws Exception {
        HttpResponse<String> response = post(
                "/api/v1/system/overview",
                "{}");

        assertEquals(405, response.statusCode());
    }

    /**
     * Sends a POST request with a JSON body to the local server.
     *
     * @param path the endpoint path
     * @param body the JSON request body
     * @return the HTTP response
     */
    private HttpResponse<String> post(String path, String body)
            throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Sends a GET request to the local server.
     *
     * @param path the endpoint path
     * @return the HTTP response
     */
    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .GET()
                .build();

        return httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Creates a valid elevator registration for testing.
     *
     * @param id the elevator identifier
     * @param floor the elevator's current floor
     * @return a valid elevator registration
     */
    private ElevatorRegistration createElevator(String id, int floor) {
        return new ElevatorRegistration(
                id,
                URI.create("http://localhost:8101"),
                createElevatorInfo(id, floor));
    }

    /**
     * Creates a valid elevator status object for testing.
     *
     * @param id the elevator identifier
     * @param floor the elevator's current floor
     * @return the elevator information
     */
    private ElevatorInfo createElevatorInfo(String id, int floor) {
        return new ElevatorInfo(
                id,
                floor,
                floor,
                Direction.NONE,
                DoorStatus.CLOSED,
                List.of());
    }
}
