package vn.pcstore.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Semaphore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Optional local LLM. No secret or customer account data needed. */
@Component
public class OllamaChatClient {
  private final ObjectMapper json;
  private final String mode;
  private final String model;
  private final URI endpoint;
  private final HttpClient http = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(2)).followRedirects(HttpClient.Redirect.NEVER).build();
  private final Semaphore available = new Semaphore(2);

  @Autowired
  public OllamaChatClient(ObjectMapper json,
      @Value("${app.chatbot.mode:auto}") String mode,
      @Value("${app.chatbot.model:qwen2.5:3b}") String model) {
    this(json, mode, model, URI.create("http://127.0.0.1:11434/api/chat"));
  }

  // Package-private constructor for local stub HTTP server tests.
  OllamaChatClient(ObjectMapper json, String mode, String model, URI endpoint) {
    this.json = json;
    this.mode = mode;
    this.model = model;
    this.endpoint = endpoint;
  }

  public Optional<String> answer(String prompt, String question) {
    if ("offline".equalsIgnoreCase(mode) || !available.tryAcquire()) return Optional.empty();
    try {
      var payload = Map.of("model", model, "stream", false,
          "options", Map.of("num_predict", 350, "temperature", 0.2),
          "messages", List.of(Map.of("role", "system", "content", prompt),
              Map.of("role", "user", "content", question)));
      var request = HttpRequest.newBuilder(endpoint)
          .timeout(Duration.ofSeconds(60)).header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
      var response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != 200) return Optional.empty();
      String answer = json.readTree(response.body()).path("message").path("content").asText("").strip();
      if (answer.isBlank()) return Optional.empty();
      return Optional.of(answer.substring(0, Math.min(answer.length(), 2500)));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return Optional.empty();
    } catch (Exception e) {
      // A missing server, model, timeout, or malformed response must not break shopping.
      // Never log a visitor's question or full LLM payload.
      return Optional.empty();
    } finally {
      available.release();
    }
  }
}
