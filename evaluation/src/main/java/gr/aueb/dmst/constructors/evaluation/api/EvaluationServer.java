package gr.aueb.dmst.constructors.evaluation.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import gr.aueb.dmst.constructors.common.ElevatorEvent;
import gr.aueb.dmst.constructors.common.Json;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class EvaluationServer {
    private int port;
    private List<ElevatorEvent> events;
    private HttpServer server;

    public EvaluationServer(int port) {
        this.port = port;
        this.events = new ArrayList<>();
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/v1/events", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                if (!exchange.getRequestMethod().equals("POST")) {
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }

                InputStream input = exchange.getRequestBody();
                String body = new String(input.readAllBytes(), StandardCharsets.UTF_8);

                try {
                    ElevatorEvent event = Json.fromJson(body, ElevatorEvent.class);
                    events.add(event);
                    System.out.println("New event: " + event);

                    byte[] response = "OK".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, response.length);
                    OutputStream output = exchange.getResponseBody();
                    output.write(response);
                    output.close();
                } catch (IllegalArgumentException e) {
                    byte[] error = "Bad Request".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(400, error.length);
                    OutputStream output = exchange.getResponseBody();
                    output.write(error);
                    output.close();
                }
            }
        });

        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public List<ElevatorEvent> getEvents() {
        return events;
    }
}