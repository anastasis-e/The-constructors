package gr.aueb.dmst.constructors.elevator.api;

import gr.aueb.dmst.constructors.common.Json;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Sends JSON messages to one server, one at a time and in order, on a
 * background thread, so the elevator never waits for the network.
 *
 * <p>Sending in order matters: the central controller must never receive an
 * older state after a newer one. While the server is unreachable, only the
 * first failure and the recovery are logged, not every message.
 */
final class JsonSender implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(JsonSender.class.getName());
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final HttpClient http;
    private final URI baseUrl;
    private final ExecutorService executor;
    /** Only used by the single sending thread. */
    private boolean failing;

    JsonSender(HttpClient http, URI baseUrl, String threadName) {
        this.http = Objects.requireNonNull(http, "http");
        this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl");
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, threadName);
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * Queues a message for sending.
     *
     * @param method the HTTP method, e.g. {@code POST}
     * @param path the path on the server, e.g. {@code /api/v1/events}
     * @param body the object to send as JSON
     * @return completes with {@code true} if the server answered with a 2xx status
     */
    CompletableFuture<Boolean> send(String method, String path, Object body) {
        String json = Json.toJson(body);
        return CompletableFuture.supplyAsync(() -> sendNow(method, path, json), executor);
    }

    private boolean sendNow(String method, String path, String json) {
        URI uri = baseUrl.resolve(path);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json))
                .build();
        try {
            int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status / 100 != 2) {
                LOG.warning(() -> method + " " + uri + " answered " + status);
                return false;
            }
            if (failing) {
                failing = false;
                LOG.info(() -> baseUrl + " is reachable again");
            }
            return true;
        } catch (IOException e) {
            if (!failing) {
                failing = true;
                LOG.warning(() -> method + " " + uri + " failed (" + describe(e)
                        + "); further failures are not logged until it is reachable again");
            }
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static String describe(IOException e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}