package vn.pcstore.web;

import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import vn.pcstore.service.ReceiptService;

@Controller
@RequiredArgsConstructor
public class ReceiptController {
  private final ReceiptService receipts;

  @GetMapping("/orders/{id}/invoice.pdf")
  public ResponseEntity<byte[]> receipt(Authentication auth, @PathVariable Long id) throws IOException {
    return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=PCStore-Don-" + id + ".pdf")
        .cacheControl(CacheControl.noStore())
        .body(receipts.pdf(auth.getName(), id));
  }
}
