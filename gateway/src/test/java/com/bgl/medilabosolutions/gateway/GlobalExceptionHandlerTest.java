package com.bgl.medilabosolutions.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpServer;
import com.bgl.medilabosolutions.gateway.exceptions.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.ResourceAccessException;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "jwt.secret=01234567890123456789012345678901")
class GlobalExceptionHandlerTest {

    private static final HttpServer backend = createBackend();

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void backendProperties(DynamicPropertyRegistry registry) {
        registry.add("BACK_USER_URI", () -> "http://localhost:" + backend.getAddress().getPort());
    }

    @AfterAll
    static void stopBackend() {
        backend.stop(0);
    }

    @Test
    void preservesBackendErrorsAndReportsConnectionFailures() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/auth/login"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> backendResponse = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(backendResponse.statusCode()).isEqualTo(503);
        assertThat(backendResponse.body()).isEqualTo("backend indisponible");

        HttpRequest protectedRequest = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/cases/1"))
                .GET()
                .build();
        assertThat(client.send(protectedRequest, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(401);

        backend.stop(0);
        HttpResponse<String> gatewayResponse = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(gatewayResponse.statusCode()).isEqualTo(502);
        assertThat(gatewayResponse.headers().firstValue("Content-Type"))
                .hasValueSatisfying(value -> assertThat(value).startsWith("application/problem+json"));
        assertThat(gatewayResponse.body()).contains("\"status\":502", "Impossible de joindre le service cible");
    }

    @Test
    void reportsConnectionTimeoutsAsGatewayTimeout() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        assertThat(handler.handleRoutingFailure(new ResourceAccessException("timeout", new SocketTimeoutException()))
                .getStatus()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT.value());
        assertThat(handler.handleRoutingFailure(new ResourceAccessException("timeout", new HttpTimeoutException("timeout")))
                .getStatus()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT.value());
    }

    private static HttpServer createBackend() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/auth/login", exchange -> {
                byte[] body = "backend indisponible".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(503, body.length);
                try (var output = exchange.getResponseBody()) {
                    output.write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException("Impossible de démarrer le service de test", ex);
        }
    }
}
