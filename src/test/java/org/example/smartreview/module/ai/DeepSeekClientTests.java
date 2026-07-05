package org.example.smartreview.module.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.example.smartreview.module.ai.service.DeepSeekClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DeepSeekClientTests {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private HttpServer server;
    private String requestBody;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void askRequestsJsonObjectResponses() throws Exception {
        startServer(200, """
                {"choices":[{"message":{"content":"{\\"answer\\":\\"ok\\",\\"locations\\":[]}"}}]}
                """);
        DeepSeekClient client = new DeepSeekClient(objectMapper, baseUrl(), "test-key", "deepseek-v4-pro");

        var result = client.ask("system", "user");

        JsonNode root = objectMapper.readTree(requestBody);
        assertThat(result.answer()).isEqualTo("ok");
        assertThat(root.path("response_format").path("type").asText()).isEqualTo("json_object");
    }

    @Test
    void askMapsInsufficientBalanceErrors() throws Exception {
        startServer(402, """
                {"error":{"message":"Insufficient Balance","type":"unknown_error","code":"invalid_request_error"}}
                """);
        DeepSeekClient client = new DeepSeekClient(objectMapper, baseUrl(), "test-key", "deepseek-v4-pro");

        assertThatThrownBy(() -> client.ask("system", "user"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("insufficient_balance");
    }

    private void startServer(int statusCode, String responseBody) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> respond(exchange, statusCode, responseBody));
        server.start();
    }

    private void respond(HttpExchange exchange, int statusCode, String responseBody) throws IOException {
        requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }
}
