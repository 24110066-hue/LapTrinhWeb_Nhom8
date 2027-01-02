package vn.pcstore.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import vn.pcstore.repository.*;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
  @Bean
  PasswordEncoder passwords() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  UserDetailsService userDetails(UserAccountRepository users) {
    return email ->
        new AccountPrincipal(
            users
                .findByEmailIgnoreCase(email)
                .orElseThrow(
                    () -> new UsernameNotFoundException("Thông tin đăng nhập không đúng")));
  }

  @Bean
  SecretKeySpec jwtKey(@Value("${app.jwt-secret}") String secret) {
    if (secret.getBytes(StandardCharsets.UTF_8).length < 32)
      throw new IllegalStateException("JWT_SECRET cần ít nhất 32 byte. Xem README.");
    return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
  }

  @Bean
  JwtEncoder encoder(SecretKeySpec key) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(key));
  }

  @Bean
  JwtDecoder decoder(SecretKeySpec key, UserAccountRepository users) {
    var d = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    OAuth2TokenValidator<Jwt> account =
        jwt -> {
          var u = users.findByEmailIgnoreCase(jwt.getSubject());
          boolean ok =
              u.isPresent()
                  && u.get().enabled
                  && !u.get().locked
                  && Objects.equals(
                      jwt.getClaimAsString("ver"), String.valueOf(u.get().tokenVersion))
                  && jwt.getAudience().contains("pcstore-api");
          return ok
              ? OAuth2TokenValidatorResult.success()
              : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        };
    d.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefaultWithIssuer("pcstore"), account));
    return d;
  }

  @Bean
  @Order(1)
  SecurityFilterChain api(HttpSecurity http, UserAccountRepository users, RateLimitFilter limiter)
      throws Exception {
    return http.securityMatcher("/api/**")
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(c -> c.disable())
        .authorizeHttpRequests(
            a -> a.requestMatchers("/api/token").permitAll().anyRequest().authenticated())
        .oauth2ResourceServer(
            o ->
                o.jwt(
                    j ->
                        j.jwtAuthenticationConverter(
                            jwt -> {
                              var u = users.findByEmailIgnoreCase(jwt.getSubject()).orElseThrow();
                              return new JwtAuthenticationToken(
                                  jwt,
                                  List.of(
                                      new org.springframework.security.core.authority
                                          .SimpleGrantedAuthority("ROLE_" + u.role)));
                            })))
        .addFilterBefore(limiter, UsernamePasswordAuthenticationFilter.class)
        .build();
  }

  @Bean
  @Order(2)
  SecurityFilterChain pages(
      HttpSecurity http, SessionAccountFilter account, RateLimitFilter limiter) throws Exception {
    return http.authorizeHttpRequests(
            a ->
                a.requestMatchers(
                        "/",
                        "/products",
                        "/products/*",
                        "/shops",
                        "/shops/*",
                        "/assets/**",
                        "/vendor/**",
                        "/uploads/**",
                        "/auth/**",
                        "/build-pc",
                        "/compare",
                        "/chatbot",
                        "/chatbot/ask",
                        "/chatbot/message",
                        "/login",
                        "/payments/vnpay/return",
                        "/payments/vnpay/ipn",
                        "/error")
                    .permitAll()
                    .requestMatchers("/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/manage/**")
                    .hasAnyRole("ADMIN", "MANAGER")
                    .requestMatchers("/seller/**")
                    .hasAnyRole("VENDOR", "ADMIN", "MANAGER")
                    .requestMatchers("/shipper/**")
                    .hasRole("SHIPPER")
                    .anyRequest()
                    .authenticated())
        .formLogin(
            f ->
                f.loginPage("/login")
                    .usernameParameter("email")
                    .defaultSuccessUrl("/", false)
                    .failureUrl("/login?error"))
        .logout(
            l ->
                l.logoutSuccessUrl("/login?logout")
                    .invalidateHttpSession(true)
                    .deleteCookies("JSESSIONID"))
        .addFilterBefore(limiter, UsernamePasswordAuthenticationFilter.class)
        .addFilterAfter(account, UsernamePasswordAuthenticationFilter.class)
        .headers(
            h ->
                h.contentSecurityPolicy(
                    c ->
                        c.policyDirectives(
                            "default-src 'self'; img-src 'self' https://res.cloudinary.com data:;"
                                + " media-src 'self' https://res.cloudinary.com; style-src 'self'"
                                + " 'unsafe-inline'; script-src 'self'; connect-src 'self' ws:"
                                + " wss:; frame-ancestors 'none'; form-action 'self'"
                                    + " https://sandbox.vnpayment.vn https://sandbox.vnpaytest.vn")))
        .build();
  }

  @Bean
  org.springframework.boot.web.servlet.FilterRegistrationBean<SessionAccountFilter>
      sessionRegistration(SessionAccountFilter f) {
    var r = new org.springframework.boot.web.servlet.FilterRegistrationBean<>(f);
    r.setEnabled(false);
    return r;
  }

  @Bean
  org.springframework.boot.web.servlet.FilterRegistrationBean<RateLimitFilter> limitRegistration(
      RateLimitFilter f) {
    var r = new org.springframework.boot.web.servlet.FilterRegistrationBean<>(f);
    r.setEnabled(false);
    return r;
  }
}
