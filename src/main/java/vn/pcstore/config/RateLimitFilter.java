package vn.pcstore.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
  private record Bucket(long window, int count) {}

  private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
  private final ConcurrentHashMap<String, Bucket> chatBuckets = new ConcurrentHashMap<>();

  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String path = req.getServletPath();
    if ("POST".equals(req.getMethod()) && (path.equals("/chatbot/message") || path.equals("/chatbot/ask"))) {
      long window = System.currentTimeMillis() / 60000;
      if (chatBuckets.size() > 10000) chatBuckets.entrySet().removeIf(e -> e.getValue().window < window);
      var bucket = chatBuckets.compute(req.getRemoteAddr(),
          (k, v) -> v == null || v.window != window ? new Bucket(window, 1) : new Bucket(window, v.count + 1));
      if (bucket.count > 12) {
        res.setStatus(429);
        if (path.equals("/chatbot/message")) {
          res.setContentType("application/json;charset=UTF-8");
          res.getWriter().write("{\"error\":\"Bạn gửi quá nhiều câu hỏi. Vui lòng thử lại sau 1 phút.\"}");
        } else {
          res.setContentType("text/plain;charset=UTF-8");
          res.getWriter().write("Bạn gửi quá nhiều câu hỏi. Vui lòng thử lại sau 1 phút, sau đó quay lại trang trợ lý.");
        }
        return;
      }
    }
    if ("POST".equals(req.getMethod())
        && (path.equals("/login") || path.startsWith("/auth/") || path.equals("/api/token"))) {
      long window = System.currentTimeMillis() / 300000;
      if (buckets.size() > 10000) buckets.entrySet().removeIf(e -> e.getValue().window < window);
      var bucket =
          buckets.compute(
              req.getRemoteAddr(),
              (k, v) ->
                  v == null || v.window != window
                      ? new Bucket(window, 1)
                      : new Bucket(window, v.count + 1));
      if (bucket.count > 30) {
        res.setStatus(429);
        res.setContentType("text/plain;charset=UTF-8");
        res.getWriter().write("Quá nhiều yêu cầu. Vui lòng thử lại sau 5 phút.");
        return;
      }
    }
    chain.doFilter(req, res);
  }
}
