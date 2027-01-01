package vn.pcstore;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class VscodeMailConfigurationTests {
  @Test
  void vscodeProfileUsesGmailSmtpAndCredentialsInsteadOfConsoleOtp() {
    new ApplicationContextRunner()
        .withInitializer(new ConfigDataApplicationContextInitializer())
        .withPropertyValues("spring.profiles.active=vscode-mysql",
            "MAIL_USERNAME=sender@pcstore.test", "MAIL_PASSWORD=test-app-password",
            "MAIL_FROM=sender@pcstore.test")
        .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
        .run(context -> {
          assertThat(context).hasNotFailed();
          var sender = context.getBean(JavaMailSenderImpl.class);
          assertThat(context.getEnvironment().getProperty("app.mail-mode")).isEqualTo("smtp");
          assertThat(sender.getHost()).isEqualTo("smtp.gmail.com");
          assertThat(sender.getPort()).isEqualTo(587);
          assertThat(sender.getUsername()).isEqualTo("sender@pcstore.test");
          assertThat(sender.getPassword()).isEqualTo("test-app-password");
          assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.auth")).isEqualTo("true");
          assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.starttls.required")).isEqualTo("true");
        });
  }
}
