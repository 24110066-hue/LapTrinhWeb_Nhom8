package vn.pcstore.web;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import vn.pcstore.service.ChatbotService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/chatbot")
public class ChatbotController {
  private final ChatbotService chatbot;

  @PostMapping(value = "/message", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> message(@RequestParam(defaultValue = "") String message,
      @RequestParam(defaultValue = "") String previousMessage) {
    try {
      return ResponseEntity.ok().cacheControl(CacheControl.noStore())
          .body(chatbot.reply(message, previousMessage));
    } catch (IllegalArgumentException e) {
      return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
          .body(Map.of("error", e.getMessage()));
    }
  }
}
