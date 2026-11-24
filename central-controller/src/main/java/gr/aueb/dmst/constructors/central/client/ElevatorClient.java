
package gr.aueb.dmst.constructors.central.client;

import gr.aueb.dmst.constructors.common.DispatchRequest;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.Json;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

/**
 * Handles HTTP communication between the central controller
 * and the registered elevator controllers.
 */
public class ElevatorClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);

    private final HttpClient httpClient;

    /**
     * Creates an elevator client with a default HTTP client.
     */
    public ElevatorClient() {
        this(HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build());
    }

    /**
     * Creates an elevator client using the supplied HTTP client.
     * This constructor also allows a custom client to be used in tests.
     *
     * @param httpClient the HTTP client used for communication
     */
    public ElevatorClient(HttpClient httpClient) {
        this.httpClient = Objects.requireNonNull(
                httpClient, "httpClient cannot be null");
    }

    /**
     * Sends a passenger destination request to an elevator.
     *
     * @param elevator the elevator that should receive the request
     * @param request the passenger request to send
     * @throws IOException if communication fails or the elevator
     *                     returns an unexpected status code
     * @throws InterruptedException if the request is interrupted
     */
    public void sendDestination(
            ElevatorRegistration elevator,
            DispatchRequest request)
            throws IOException, InterruptedException {

        Objects.requireNonNull(elevator, "elevator cannot be null");
        Objects.requireNonNull(request, "request cannot be null");

        URI endpoint = createEndpoint(
                elevator, "/api/v1/elevators/"
                        + elevator.elevatorId() + "/destinations");

        HttpRequest httpRequest = HttpRequest.newBuilder(endpoint)
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        Json.toJson(request)))
                .build();

        HttpResponse<String> response = httpClient.send(
                httpRequest, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 202) {
            throw new IOException(
                    "Elevator " + elevator.elevatorId()
                            + " rejected the destination request. HTTP status: "
                            + response.statusCode());
        }
    }

    /**
     * Retrieves the current status of an elevator.
     *
     * @param elevator the elevator whose status should be retrieved
     * @return the elevator's current information
     * @throws IOException if communication fails or the response has
     *                     an unexpected HTTP status code
     * @throws IllegalArgumentException if the response contains invalid JSON
     * @throws InterruptedException if the request is interrupted
     */
    public ElevatorInfo getStatus(ElevatorRegistration elevator)
            throws IOException, InterruptedException {

        Objects.requireNonNull(elevator, "elevator cannot be null");

        URI endpoint = createEndpoint(
                elevator, "/api/v1/elevators/"
                        + elevator.elevatorId() + "/status");

        HttpRequest httpRequest = HttpRequest.newBuilder(endpoint)
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                httpRequest, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Could not retrieve status from elevator "
                            + elevator.elevatorId()
                            + ". HTTP status: " + response.statusCode());
        }

        return Json.fromJson(response.body(), ElevatorInfo.class);
    }

    /**
     * Builds an endpoint URI using the elevator's registered base URL.
     *
     * @param elevator the registered elevator
     * @param path the API endpoint path
     * @return the complete endpoint URI
     */
    private URI createEndpoint(
            ElevatorRegistration elevator, String path) {

        URI baseUrl = elevator.url();

        if (!baseUrl.isAbsolute()
                || baseUrl.getHost() == null
                || !("http".equalsIgnoreCase(baseUrl.getScheme())
                || "https".equalsIgnoreCase(baseUrl.getScheme()))) {
            throw new IllegalArgumentException(
                    "Elevator URL must be an absolute HTTP or HTTPS URL");
        }

        return baseUrl.resolve(path);
    }
}
