
package gr.aueb.dmst.constructors.central;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import gr.aueb.dmst.constructors.central.client.ElevatorClient;
import gr.aueb.dmst.constructors.central.config.CentralConfig;
import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;
import gr.aueb.dmst.constructors.central.strategy.DispatchDecision;
import gr.aueb.dmst.constructors.common.DispatchRequest;
import gr.aueb.dmst.constructors.common.DispatchResponse;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorRequest;
import gr.aueb.dmst.constructors.common.Json;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * HTTP server of the central controller.
 * Receives passenger requests, elevator registrations
 * and requests for the system overview.
 */
public class CentralServer {

    /** Stores the server configuration. */
    private final CentralConfig config;

    /** Coordinates passenger requests and elevator selection. */
    private final CentralController centralController;

    /** Stores all registered elevators and their latest information. */
    private final ElevatorRegistry elevatorRegistry;

    /** Sends destination commands to individual elevators. */
    private final ElevatorClient elevatorClient;

    /** Handles incoming HTTP requests. */
    private final HttpServer server;

    /**
     * Creates the central HTTP server and registers its endpoints.
     *
     * @param config the server configuration
     * @param centralController coordinates elevator selection
     * @param elevatorRegistry stores registered elevators
     * @param elevatorClient communicates with elevator controllers
     * @throws IOException if the server cannot bind to its configured port
     */
    public CentralServer(
            CentralConfig config,
            CentralController centralController,
            ElevatorRegistry elevatorRegistry,
            ElevatorClient elevatorClient) throws IOException {

        this.config = Objects.requireNonNull(
                config, "config cannot be null");

        this.centralController = Objects.requireNonNull(
                centralController, "centralController cannot be null");

        this.elevatorRegistry = Objects.requireNonNull(
                elevatorRegistry, "elevatorRegistry cannot be null");

        this.elevatorClient = Objects.requireNonNull(
                elevatorClient, "elevatorClient cannot be null");

        // Create the HTTP server using the configured port.
        server = HttpServer.create(
                new InetSocketAddress(config.getPort()), 0);

        // Register the endpoints handled by the central controller.
        server.createContext("/api/v1/dispatch", this::handleDispatch);
        server.createContext("/api/v1/elevators", this::handleRegistration);
        server.createContext(
                "/api/v1/system/overview", this::handleOverview);
    }

    /**
     * Starts accepting HTTP requests.
     */
    public void start() {
        server.start();
    }

    /**
     * Stops the HTTP server immediately.
     */
    public void stop() {
        server.stop(0);
    }

    /**
     * Handles passenger requests sent to POST /api/v1/dispatch.
     *
     * The central controller selects an elevator, then the elevator
     * client sends the destination command to that elevator.
     *
     * @param exchange the incoming HTTP exchange
     * @throws IOException if the HTTP response cannot be sent
     */
    private void handleDispatch(HttpExchange exchange)
            throws IOException {

        if (!exchange.getRequestURI().getPath()
                .equals("/api/v1/dispatch")) {
            sendError(exchange, 404, "Endpoint not found");
            return;
        }

        if (!requireMethod(exchange, "POST")) {
            return;
        }

        // Read the incoming request separately from the dispatch process.
        String requestBody;

        try {
            requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
        } catch (IOException exception) {
            sendError(exchange, 400, "Could not read request body");
            return;
        }

        // Convert the JSON body into a passenger request.
        ElevatorRequest request;

        try {
            request = Json.fromJson(
                    requestBody, ElevatorRequest.class);

            if (request == null) {
                throw new IllegalArgumentException(
                        "Request body cannot be empty");
            }

            validateFloor(request.sourceFloor(), "sourceFloor");
            validateFloor(
                    request.destinationFloor(), "destinationFloor");

        } catch (IllegalArgumentException exception) {
            sendError(exchange, 400, exception.getMessage());
            return;
        }

        // Ask the central controller to select the best elevator.
        Optional<DispatchDecision> decision =
                centralController.selectElevator(request);

        if (decision.isEmpty()) {
            sendError(exchange, 503, "No available elevator");
            return;
        }

        DispatchDecision selected = decision.get();
        String requestId = UUID.randomUUID().toString();

        // Convert the passenger request into an elevator command.
        DispatchRequest dispatchRequest = new DispatchRequest(
                requestId,
                request.sourceFloor(),
                request.destinationFloor());

        // Send the command before confirming the assignment.
        try {
            elevatorClient.sendDestination(
                    selected.elevator(), dispatchRequest);

        } catch (IOException exception) {
            sendError(
                    exchange, 503,
                    "Could not communicate with the selected elevator");
            return;

        } catch (InterruptedException exception) {
            // Preserve the interruption signal for the current thread.
            Thread.currentThread().interrupt();

            sendError(
                    exchange, 503,
                    "The elevator request was interrupted");
            return;
        }

        // Return the selected elevator and estimated arrival time.
        DispatchResponse response = new DispatchResponse(
                requestId,
                selected.elevator().elevatorId(),
                selected.estimatedArrivalSeconds());

        sendJson(exchange, 200, response);
    }

    /**
     * Handles elevator registrations sent to POST /api/v1/elevators.
     *
     * @param exchange the incoming HTTP exchange
     * @throws IOException if the HTTP response cannot be sent
     */
    private void handleRegistration(HttpExchange exchange)
            throws IOException {

        if (!exchange.getRequestURI().getPath()
                .equals("/api/v1/elevators")) {
            sendError(exchange, 404, "Endpoint not found");
            return;
        }

        if (!requireMethod(exchange, "POST")) {
            return;
        }

        // Read the registration body before validating its contents.
        String requestBody;

        try {
            requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
        } catch (IOException exception) {
            sendError(exchange, 400, "Could not read request body");
            return;
        }

        try {
            // Convert the JSON body into an elevator registration.
            ElevatorRegistration registration = Json.fromJson(
                    requestBody, ElevatorRegistration.class);

            if (registration == null) {
                throw new IllegalArgumentException(
                        "Registration body cannot be empty");
            }

            validateElevatorUrl(registration.url());
            validateElevatorInfo(registration.status());

            // Register the elevator without exceeding the configured capacity.
            elevatorRegistry.register(
                    registration, config.getElevators());

            // The registration succeeded and has no response body.
            exchange.sendResponseHeaders(201, -1);
            exchange.close();

        } catch (IllegalArgumentException exception) {
            sendError(exchange, 400, exception.getMessage());
        }
    }

    /**
     * Handles requests sent to GET /api/v1/system/overview.
     *
     * Returns the configured number of floors and the latest
     * information available for every registered elevator.
     *
     * @param exchange the incoming HTTP exchange
     * @throws IOException if the HTTP response cannot be sent
     */
    private void handleOverview(HttpExchange exchange)
            throws IOException {

        if (!exchange.getRequestURI().getPath()
                .equals("/api/v1/system/overview")) {
            sendError(exchange, 404, "Endpoint not found");
            return;
        }

        if (!requireMethod(exchange, "GET")) {
            return;
        }

        // Sort elevators by ID to keep the response deterministic.
        List<ElevatorInfo> elevators = elevatorRegistry.getAll()
                .stream()
                .map(ElevatorRegistration::status)
                .sorted(Comparator.comparing(ElevatorInfo::elevatorId))
                .toList();

        SystemOverview overview = new SystemOverview(
                config.getFloors(), elevators);

        sendJson(exchange, 200, overview);
    }

    /**
     * Checks whether a floor belongs to the configured building.
     *
     * @param floor the floor to validate
     * @param fieldName the name of the corresponding request field
     */
    private void validateFloor(int floor, String fieldName) {
        if (floor < 0 || floor >= config.getFloors()) {
            throw new IllegalArgumentException(
                    fieldName + " must be between 0 and "
                            + (config.getFloors() - 1));
        }
    }

    /**
     * Validates the URL used to communicate with an elevator.
     *
     * @param url the elevator's registered base URL
     */
    private void validateElevatorUrl(URI url) {
        if (!url.isAbsolute()
                || url.getHost() == null
                || !("http".equalsIgnoreCase(url.getScheme())
                || "https".equalsIgnoreCase(url.getScheme()))) {
            throw new IllegalArgumentException(
                    "Elevator URL must be an absolute HTTP or HTTPS URL");
        }
    }

    /**
     * Checks that all floors in an elevator's status are valid.
     *
     * @param status the elevator's current information
     */
    private void validateElevatorInfo(ElevatorInfo status) {
        validateFloor(status.currentFloor(), "currentFloor");
        validateFloor(status.targetFloor(), "targetFloor");

        for (int stop : status.nextStops()) {
            validateFloor(stop, "nextStops");
        }
    }

    /**
     * Checks the HTTP method required by an endpoint.
     *
     * @param exchange the incoming HTTP exchange
     * @param expectedMethod the required method
     * @return true if the method is correct
     * @throws IOException if the error response cannot be sent
     */
    private boolean requireMethod(
            HttpExchange exchange, String expectedMethod)
            throws IOException {

        if (!exchange.getRequestMethod().equalsIgnoreCase(expectedMethod)) {
            exchange.getResponseHeaders().set("Allow", expectedMethod);
            sendError(exchange, 405, "Method not allowed");
            return false;
        }

        return true;
    }

    /**
     * Sends an object as a JSON HTTP response.
     *
     * @param exchange the HTTP exchange
     * @param statusCode the HTTP status code
     * @param response the object to serialize
     * @throws IOException if the response cannot be sent
     */
    private void sendJson(
            HttpExchange exchange, int statusCode, Object response)
            throws IOException {

        byte[] responseBytes = Json.toJson(response)
                .getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=utf-8");

        exchange.sendResponseHeaders(
                statusCode, responseBytes.length);

        try (var output = exchange.getResponseBody()) {
            output.write(responseBytes);
        }
    }

    /**
     * Sends a JSON error response using the format defined
     * in the shared REST interface.
     *
     * @param exchange the HTTP exchange
     * @param statusCode the HTTP error status
     * @param message a short description of the error
     * @throws IOException if the response cannot be sent
     */
    private void sendError(
            HttpExchange exchange, int statusCode, String message)
            throws IOException {

        sendJson(exchange, statusCode, new ErrorResponse(message));
    }

    /** Represents the response of GET /api/v1/system/overview. */
    private record SystemOverview(
            int floors, List<ElevatorInfo> elevators) {
    }

    /** Represents the JSON body returned when a request fails. */
    private record ErrorResponse(String error) {
    }
}
