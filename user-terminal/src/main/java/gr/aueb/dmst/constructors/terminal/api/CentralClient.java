package gr.aueb.dmst.constructors.terminal.api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Sends passenger requests to the Central REST API. */
public final class CentralClient {
    private static final Pattern ELEVATOR_ID = Pattern.compile(
            "\\\"(?:elevatorId|assignedElevator)\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private final HttpClient httpClient;
    private final URI endpoint;

    public CentralClient(URI centralBaseUrl) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build();
        String base = centralBaseUrl.toString().replaceAll("/+$", "");
        this.endpoint = URI.create(base + "/api/v1/requests");
    }

    /** Uses provisional JSON field names until docs/interfaces.md is confirmed. */
    public String requestElevator(int sourceFloor, int destinationFloor)
            throws IOException, InterruptedException {
        String json = "{\"sourceFloor\":" + sourceFloor
                + ",\"destinationFloor\":" + destinationFloor + "}";
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Central returned HTTP " + response.statusCode()
                    + ": " + response.body());
        }
        Matcher matcher = ELEVATOR_ID.matcher(response.body());
        if (!matcher.find()) {
            throw new IOException("Missing elevatorId in Central response: " + response.body());
        }
        return matcher.group(1);
    }
}
