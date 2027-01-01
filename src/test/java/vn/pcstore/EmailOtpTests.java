package vn.pcstore;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.config.ProductPhotoUpdate;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;

@SpringBootTest(properties = {
  "spring.datasource.url=jdbc:h2:mem:emailtest;MODE=MySQL;DB_CLOSE_DELAY=-1",
  "app.mail-mode=smtp", "app.mail-from=sender@pcstore.test",
  "spring.mail.host=127.0.0.1", "spring.mail.username=", "spring.mail.password=",
  "spring.mail.properties.mail.smtp.auth=false",
  "spring.mail.properties.mail.smtp.starttls.enable=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmailOtpTests {
  static final TestSmtp smtp = new TestSmtp();
  @DynamicPropertySource
  static void mailPort(DynamicPropertyRegistry r) { r.add("spring.mail.port", smtp::port); }
  @Autowired AuthService auth;
  @Autowired OtpMailService mail;
  @Autowired UserAccountRepository users;
  @Autowired OtpTokenRepository otps;
  @Autowired PasswordEncoder passwords;
  @Autowired TokenService tokens;
  @Autowired MockMvc mvc;
  @Autowired ProductRepository products;
  @Autowired ProductPhotoUpdate photos;

  @AfterAll static void close() throws Exception { smtp.close(); }

  @Test
  void differentRecipientAddressesReceiveSeparateAccountOtps() throws Exception {
    String first = "otp-recipient-a@gmail.com";
    String second = "otp-recipient-b@outlook.com";
    auth.register(first, "Recipient A", "Initial@123");
    var firstMail = smtp.message();
    auth.register(second, "Recipient B", "Initial@123");
    var secondMail = smtp.message();
    assertThat(firstMail.getAllRecipients()).hasSize(1);
    assertThat(secondMail.getAllRecipients()).hasSize(1);
    assertThat(firstMail.getAllRecipients()[0].toString()).isEqualTo(first);
    assertThat(secondMail.getAllRecipients()[0].toString()).isEqualTo(second);
    auth.verify(first, "ACTIVATE", otp(firstMail), "");
    assertThat(users.findByEmailIgnoreCase(first).orElseThrow().enabled).isTrue();
    assertThat(users.findByEmailIgnoreCase(second).orElseThrow().enabled).isFalse();
    auth.verify(second, "ACTIVATE", otp(secondMail), "");
    assertThat(users.findByEmailIgnoreCase(second).orElseThrow().enabled).isTrue();
  }

  @Test
  void deliversActivationAndResetThroughSmtpAndLoginLogoutWorks() throws Exception {
    String email = "realflow@pcstore.test";
    mvc.perform(post("/auth/register").with(csrf()).param("email", email)
        .param("name", "Email Test").param("password", "Initial@123"))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("/auth/otp?*"));
    MimeMessage activation = smtp.message();
    assertThat(activation.getAllRecipients()[0].toString()).isEqualTo(email);
    assertThat(activation.getSubject()).contains("kích hoạt");
    String code = otp(activation);
    var user = users.findByEmailIgnoreCase(email).orElseThrow();
    assertThat(user.enabled).isFalse();
    assertThat(user.password).isNotEqualTo("Initial@123");
    assertThat(passwords.matches("Initial@123", user.password)).isTrue();
    var stored = otps.findByOwnerIdAndPurpose(user.id, "ACTIVATE").orElseThrow();
    assertThat(stored.codeHash).isNotEqualTo(code);
    assertThat(passwords.matches(code, stored.codeHash)).isTrue();
    assertThatThrownBy(() -> tokens.token(email, "Initial@123")).isInstanceOf(BadCredentialsException.class);
    auth.verify(email, "ACTIVATE", code, "");
    assertThatThrownBy(() -> auth.verify(email, "ACTIVATE", code, "")).isInstanceOf(IllegalArgumentException.class);
    assertThat(tokens.token(email, "Initial@123")).containsKey("access_token");
    auth.request(email, "RESET");
    MimeMessage reset = smtp.message();
    assertThat(reset.getSubject()).contains("đặt lại mật khẩu");
    auth.verify(email, "RESET", otp(reset), "Changed@456");
    assertThatThrownBy(() -> tokens.token(email, "Initial@123")).isInstanceOf(BadCredentialsException.class);
    assertThat(tokens.token(email, "Changed@456")).containsKey("access_token");
    var login = mvc.perform(post("/login").with(csrf()).param("email", email)
        .param("password", "Changed@456")).andExpect(redirectedUrl("/")).andReturn();
    var session = (MockHttpSession) login.getRequest().getSession(false);
    assertThat(session).isNotNull();
    mvc.perform(get("/account").session(session)).andExpect(status().isOk());
    mvc.perform(post("/logout").session(session).with(csrf()))
        .andExpect(redirectedUrl("/login?logout"));
    assertThat(session.isInvalid()).isTrue();
    mvc.perform(get("/account")).andExpect(status().is3xxRedirection());
  }

  @Test
  void missingConfigurationRollsBackAndHidesTechnicalDetails() throws Exception {
    ReflectionTestUtils.setField(mail, "auth", true);
    try {
      long count = otps.count();
      mvc.perform(post("/auth/register").with(csrf()).param("email", "failed@pcstore.test")
          .param("name", "Failed Delivery").param("password", "Initial@123"))
          .andExpect(status().isServiceUnavailable())
          .andExpect(content().string(org.hamcrest.Matchers.containsString("Không thể gửi mã xác nhận lúc này")))
          .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("MAIL_USERNAME"))))
          .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("MAIL_PASSWORD"))))
          .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("pcstore-local.properties"))));
      assertThat(users.findByEmailIgnoreCase("failed@pcstore.test")).isEmpty();
      assertThat(otps.count()).isEqualTo(count);
    } finally { ReflectionTestUtils.setField(mail, "auth", false); }
  }

  @Test
  void smtpRejectionDoesNotLeaveAnUnusableAccount() throws Exception {
    smtp.rejectRecipient = true;
    try {
      long count = otps.count();
      mvc.perform(post("/auth/register").with(csrf()).param("email", "rejected@pcstore.test")
          .param("name", "Rejected Delivery").param("password", "Initial@123"))
          .andExpect(status().isServiceUnavailable())
          .andExpect(content().string(org.hamcrest.Matchers.containsString("Không thể gửi mã xác nhận lúc này")));
      assertThat(users.findByEmailIgnoreCase("rejected@pcstore.test")).isEmpty();
      assertThat(otps.count()).isEqualTo(count);
    } finally { smtp.rejectRecipient = false; }
  }

  @Test
  @Transactional
  void upgradesOldPicturesAndKeepsCustomUploadsAndFooter() throws Exception {
    var list = products.findAll();
    list.get(0).image = "/assets/ram.svg";
    list.get(1).image = "https://res.cloudinary.com/test/image/upload/custom.jpg";
    products.saveAllAndFlush(list);
    photos.run();
    photos.run();
    assertThat(products.findById(list.get(0).id).orElseThrow().image).isEqualTo("/assets/products/ram.jpg");
    assertThat(products.findById(list.get(1).id).orElseThrow().image).endsWith("/custom.jpg");
    mvc.perform(get("/")).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("0376231388")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("pcstore123@gmail.com")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("https://ttgshop.vn/chinh-sach-bao-mat")));
    for (String type : List.of("pc", "cpu", "gpu", "ram", "ssd", "board")) {
      mvc.perform(get("/assets/products/" + type + ".jpg")).andExpect(status().isOk());
    }
  }

  static String otp(MimeMessage message) throws Exception {
    var match = Pattern.compile("(?<![0-9])[0-9]{6}(?![0-9])").matcher(message.getContent().toString());
    assertThat(match.find()).isTrue();
    return match.group();
  }

  /** Local SMTP endpoint: exercises JavaMail delivery without external credentials. */
  static class TestSmtp implements AutoCloseable {
    final ServerSocket server;
    volatile boolean rejectRecipient;
    final BlockingQueue<String> inbox = new LinkedBlockingQueue<>();
    final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "test-smtp"); t.setDaemon(true); return t;
    });
    TestSmtp() {
      try { server = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1")); }
      catch (IOException e) { throw new UncheckedIOException(e); }
      worker.submit(() -> {
        while (!server.isClosed()) {
          try (Socket socket = server.accept()) {
            socket.setSoTimeout(10000);
            var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            var out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            out.print("220 localhost test SMTP\r\n"); out.flush();
            String line;
            while ((line = in.readLine()) != null) {
              if (line.startsWith("RCPT TO:") && rejectRecipient) {
                out.print("550 Recipient rejected\r\n");
              } else if (line.equalsIgnoreCase("DATA")) {
                out.print("354 Send message\r\n"); out.flush();
                StringBuilder data = new StringBuilder();
                while ((line = in.readLine()) != null && !line.equals("."))
                  data.append(line.startsWith("..") ? line.substring(1) : line).append("\r\n");
                inbox.add(data.toString());
                out.print("250 Accepted\r\n");
              } else if (line.equalsIgnoreCase("QUIT")) {
                out.print("221 Bye\r\n"); out.flush(); break;
              } else { out.print("250 OK\r\n"); }
              out.flush();
            }
          } catch (IOException ignored) { /* shutdown or disconnected client */ }
        }
      });
    }
    int port() { return server.getLocalPort(); }
    MimeMessage message() throws Exception {
      String raw = inbox.poll(10, TimeUnit.SECONDS);
      assertThat(raw).as("SMTP received an email").isNotNull();
      return new MimeMessage(Session.getInstance(new Properties()),
          new ByteArrayInputStream(raw.getBytes(StandardCharsets.UTF_8)));
    }
    public void close() throws IOException { server.close(); worker.shutdownNow(); }
  }
}
