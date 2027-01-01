package vn.pcstore.config;

import java.util.*;
import java.util.concurrent.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

@Configuration
@EnableWebSocket
public class SocketConfig implements WebSocketConfigurer {
  private final Notifications handler;

  public SocketConfig(Notifications handler) {
    this.handler = handler;
  }

  public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    registry
        .addHandler(handler, "/ws/notifications")
        .addInterceptors(new HttpSessionHandshakeInterceptor());
  }

  @Component
  public static class Notifications extends TextWebSocketHandler {
    private final Map<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession s) throws Exception {
      if (s.getPrincipal() == null) {
        s.close(CloseStatus.POLICY_VIOLATION);
        return;
      }
      sessions
          .computeIfAbsent(s.getPrincipal().getName(), k -> ConcurrentHashMap.newKeySet())
          .add(new ConcurrentWebSocketSessionDecorator(s, 5000, 65536));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
      if (s.getPrincipal() != null) {
        var set = sessions.get(s.getPrincipal().getName());
        if (set != null) {
          set.removeIf(x -> x.getId().equals(s.getId()));
          if (set.isEmpty()) sessions.remove(s.getPrincipal().getName(), set);
        }
      }
    }

    public void send(String email, String message) {
      var set = sessions.get(email);
      if (set != null)
        for (var s : set)
          try {
            if (s.isOpen()) s.sendMessage(new TextMessage(message));
          } catch (Exception ignored) {
            try {
              s.close();
            } catch (Exception e) {
              /* closed */
            }
          }
    }
  }
}
