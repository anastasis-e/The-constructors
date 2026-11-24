package gr.aueb.dmst.constructors.elevator.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import gr.aueb.dmst.constructors.common.DispatchRequest;
import gr.aueb.dmst.constructors.common.Json;
import gr.aueb.dmst.constructors.elevator.service.ElevatorController;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The elevator's REST interface.
 *
 * <table>
 *   <caption>Endpoints</caption>
 *   <tr><th>Method and path</th><th>Body</th><th>Answer</th></tr>
 *   <tr><td>{@code POST /api/v1/elevators/{id}/destinations}</td>
 *       <td>{@code DispatchRequest}</td><td>{@code 202}, no body</td></tr>
 *   <tr><td>{@code GET /api/v1/elevators/{id}/status}</td><td>none</td>
 *       <td>{@code 200} with the current {@code ElevatorInfo}</td></tr>
 * </table>
 *
 * <p>The paths follow {@code docs/interfaces.md}. Errors are answered with {@code {"error": "..."}}: {@code 400} for invalid data,
 * {@code 404} for an unknown path and {@code 405} for a wrong method.
 */
public final class ElevatorServer {

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final ElevatorController controller;
    private final String destinationsPath;
    private final String statusPath;

    /**
     * Creates the server; call {@link #start()} to start answering.
     *
     * @param port the port to listen on, or {@code 0} for any free port
     * @param controller the elevator to control
     * @throws IOException if the port cannot be used
     */
    public ElevatorServer(int port, ElevatorController controller) throws IOException {
        this.controller = Objects.requireNonNull(controller, "controller");
        String base = "/api/v1/elevators/" + controller.snapshot().elevatorId();
        this.destinationsPath = base + "/destinations";
        this.statusPath = base + "/status";
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext(destinationsPath, this::handleDestinations);
        server.createContext(statusPath, this::handleStatus);
        server.setExecutor(executor);
    }

    /** Starts answering requests. */
    public void start() {
        server.start();
    }

    /** Stops answering requests. */
    public void stop() {
        server.stop(0);
        executor.shutdown();
    }

    /**
     * Returns the port the server listens on.
     *
     * @return the port, useful when created with port {@code 0}
     */
    public int port() {
        return server.getAddress().getPort();
    }

    private void handleDestinations(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!checkRequest(exchange, destinationsPath, "POST")) {
                return;
            }
            String body = new String(exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
            try {
                DispatchRequest request = Json.fromJson(body, DispatchRequest.class);
                if (request == null) {
                    throw new IllegalArgumentException("A DispatchRequest is required");
                }
                controller.accept(request);
            } catch (IllegalArgumentException e) {
                sendError(exchange, 400, e.getMessage());
                return;
            }
            exchange.sendResponseHeaders(202, -1);
        }
    }

    private void handleStatus(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (checkRequest(exchange, statusPath, "GET")) {
                sendJson(exchange, 200, controller.snapshot());
            }
        }
    }

    /** Answers with an error and returns {@code false} if the path or method is wrong. */
    private static boolean checkRequest(HttpExchange exchange, String path, String method)
            throws IOException {
        if (!exchange.getRequestURI().getPath().equals(path)) {
            sendError(exchange, 404, "Unknown path: " + exchange.getRequestURI().getPath());
            return false;
        }
        if (!exchange.getRequestMethod().equals(method)) {
            exchange.getResponseHeaders().set("Allow", method);
            sendError(exchange, 405, "Use " + method + " for " + path);
            return false;
        }
        return true;
    }

    private static void sendError(HttpExchange exchange, int status, String message)
            throws IOException {
        String text = Objects.requireNonNullElse(message, "Invalid request");
        sendJson(exchange, status, Map.of("error", text));
    }

    private static void sendJson(HttpExchange exchange, int status, Object body)
            throws IOException {
        byte[] bytes = Json.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}