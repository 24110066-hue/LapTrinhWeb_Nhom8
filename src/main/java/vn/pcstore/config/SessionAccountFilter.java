package vn.pcstore.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.pcstore.repository.UserAccountRepository;

@Component
@RequiredArgsConstructor
public class SessionAccountFilter extends OncePerRequestFilter {
  private final UserAccountRepository users;

  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth != null && auth.getPrincipal() instanceof AccountPrincipal principal) {
      var found = users.findByEmailIgnoreCase(principal.getUsername());
      if (found.isEmpty()
          || !found.get().enabled
          || found.get().locked
          || found.get().tokenVersion != principal.tokenVersion) {
        SecurityContextHolder.clearContext();
        var session = req.getSession(false);
        if (session != null) session.invalidate();
      } else {
        var fresh = new AccountPrincipal(found.get());
        var updated = new UsernamePasswordAuthenticationToken(fresh, null, fresh.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(updated);
      }
    }
    chain.doFilter(req, res);
  }
}
