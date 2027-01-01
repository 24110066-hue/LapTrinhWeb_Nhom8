package vn.pcstore.service;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class OllamaChatClientTests {
  @Test void actualHttpJsonContractAndResponseParsingWithStubServer() throws Exception {
    var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    var body = new AtomicReference<String>();
    server.createContext("/api/chat", exchange -> {
      body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
      byte[] answer = "{\"message\":{\"content\":\"Xin chào PCStore!\"}}".getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", "application/json");
      exchange.sendResponseHeaders(200, answer.length);
      try (var stream = exchange.getResponseBody()) { stream.write(answer); }
    });
    server.start();
    try {
      var json = new ObjectMapper();
      var endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/chat");
      var client = new OllamaChatClient(json, "auto", "qwen2.5:3b", endpoint);
      assertThat(client.answer("Tư vấn PC", "VGA")).contains("Xin chào PCStore!");
      var payload = json.readTree(body.get());
      assertThat(payload.path("model").asText()).isEqualTo("qwen2.5:3b");
      assertThat(payload.path("stream").asBoolean()).isFalse();
      assertThat(payload.path("messages").get(1).path("content").asText()).isEqualTo("VGA");
      body.set(null);
      var offline = new OllamaChatClient(json, "offline", "qwen2.5:3b", endpoint);
      assertThat(offline.answer("Tư vấn PC", "VGA")).isEmpty();
      assertThat(body.get()).isNull();
    } finally { server.stop(0); }
  }

  @Test void httpErrorFallsBack() throws Exception {
    var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/api/chat", exchange -> { exchange.sendResponseHeaders(404, -1); exchange.close(); });
    server.start();
    try {
      var client = new OllamaChatClient(new ObjectMapper(), "auto", "missing-model",
          URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/chat"));
      assertThat(client.answer("Tư vấn PC", "VGA")).isEmpty();
    } finally { server.stop(0); }
  }
}
