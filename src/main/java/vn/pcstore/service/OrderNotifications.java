package vn.pcstore.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.*;
import vn.pcstore.config.SocketConfig;

@Component
@RequiredArgsConstructor
public class OrderNotifications {
  public record Event(String email, String message) {}

  private final SocketConfig.Notifications sockets;

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void afterCommit(Event event) {
    sockets.send(event.email(), event.message());
  }
}
