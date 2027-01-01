package vn.pcstore;

import static org.assertj.core.api.Assertions.*;

import java.net.*;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.datasource.url=jdbc:h2:mem:transport;MODE=MySQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@DirtiesContext
class TransportTests {
  @LocalServerPort int port;
  @Autowired UserAccountRepository users;
  @Autowired ProductRepository products;
  @Autowired AddressRepository addresses;
  @Autowired CarrierRepository carriers;
  @Autowired CartService carts;
  @Autowired OrderService orders;

  @Test
  void realHttpLoginRenderingAndAuthenticatedWebsocketAfterCommit() throws Exception {
    String root = "http://localhost:" + port;
    var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    var client = HttpClient.newBuilder().cookieHandler(cookies).build();
    var login =
        client.send(
            HttpRequest.newBuilder(URI.create(root + "/login")).GET().build(),
            HttpResponse.BodyHandlers.ofString());
    var matcher = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(login.body());
    assertThat(matcher.find()).isTrue();
    String form =
        "email=user%40pcstore.vn&password=Demo%4012345&_csrf="
            + URLEncoder.encode(matcher.group(1), java.nio.charset.StandardCharsets.UTF_8);
    var response =
        client.send(
            HttpRequest.newBuilder(URI.create(root + "/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build(),
            HttpResponse.BodyHandlers.ofString());
    assertThat(response.statusCode()).isEqualTo(302);
    var page =
        client.send(
            HttpRequest.newBuilder(URI.create(root + "/account")).GET().build(),
            HttpResponse.BodyHandlers.ofString());
    assertThat(page.statusCode()).isEqualTo(200);
    assertThat(page.body()).contains("Sổ địa chỉ nhận hàng");
    var user = users.findByEmailIgnoreCase("user@pcstore.vn").orElseThrow();
    var p = products.findAll().get(0);
    carts.add(user.email, p.id, 1);
    var order =
        orders
            .checkout(
                user.email,
                addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(user.id).get(0).id,
                carriers.findAll().get(0).id,
                "COD",
                "",
                UUID.randomUUID().toString())
            .get(0);
    var received = new CompletableFuture<String>();
    var socket =
        client
            .newWebSocketBuilder()
            .buildAsync(
                URI.create("ws://localhost:" + port + "/ws/notifications"),
                new WebSocket.Listener() {
                  public void onOpen(WebSocket s) {
                    s.request(1);
                  }

                  public CompletionStage<?> onText(WebSocket s, CharSequence data, boolean last) {
                    received.complete(data.toString());
                    s.request(1);
                    return null;
                  }

                  public void onError(WebSocket s, Throwable e) {
                    received.completeExceptionally(e);
                  }
                })
            .get(10, TimeUnit.SECONDS);
    orders.transition("vendor@pcstore.vn", order.id, OrderStatus.CONFIRMED, "");
    assertThat(received.get(10, TimeUnit.SECONDS)).contains("Đã xác nhận");
    socket.sendClose(WebSocket.NORMAL_CLOSURE, "done").get(5, TimeUnit.SECONDS);
    var detail =
        client.send(
            HttpRequest.newBuilder(URI.create(root + "/orders/" + order.id)).GET().build(),
            HttpResponse.BodyHandlers.ofString());
    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(detail.body()).contains("Đã xác nhận");
  }
}
