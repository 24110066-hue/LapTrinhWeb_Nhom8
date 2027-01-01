package vn.pcstore.web;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import vn.pcstore.service.ChatbotService;

/** Server-rendered alternative works without the floating widget's JavaScript. */
@Controller
@RequiredArgsConstructor
@RequestMapping("/chatbot")
public class ChatbotPageController {
  private final ChatbotService chatbot;

  @GetMapping
  public String chatbotPage(Model model, HttpServletResponse response) {
    response.setHeader("Cache-Control", "no-store");
    model.addAttribute("previousMessage", "");
    return "chatbot";
  }

  @PostMapping(value = "/ask", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
  public String ask(@RequestParam(defaultValue = "") String message,
      @RequestParam(defaultValue = "") String previousMessage, Model model,
      HttpServletResponse response) {
    response.setHeader("Cache-Control", "no-store");
    try {
      var reply = chatbot.reply(message, previousMessage);
      model.addAttribute("chatReply", reply);
      model.addAttribute("question", message.strip());
      model.addAttribute("previousMessage", message.strip());
    } catch (IllegalArgumentException e) {
      response.setStatus(400);
      model.addAttribute("chatError", e.getMessage());
      model.addAttribute("previousMessage", "");
    }
    return "chatbot";
  }
}
