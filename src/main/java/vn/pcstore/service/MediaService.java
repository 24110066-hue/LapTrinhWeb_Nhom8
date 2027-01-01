package vn.pcstore.service;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaService {
  @Value("${app.upload-dir}")
  String directory;

  @Value("${app.cloudinary.cloud-name}")
  String cloud;

  @Value("${app.cloudinary.api-key}")
  String key;

  @Value("${app.cloudinary.api-secret}")
  String secret;

  @Value("${app.demo}")
  boolean demo;

  public record Upload(String url, String type) {}

  public Upload upload(MultipartFile file, boolean imageOnly) {
    if (file == null || file.isEmpty()) return new Upload("", "");
    Rule.require(file.getSize() <= 10 * 1024 * 1024, "Tệp tối đa 10MB");
    try {
      byte[] bytes = file.getBytes();
      String ext = extension(bytes);
      Rule.require(!ext.isEmpty(), "Chỉ nhận ảnh JPG/PNG/GIF/WebP hoặc video MP4/WebM hợp lệ");
      boolean video = ext.equals("mp4") || ext.equals("webm");
      Rule.require(!imageOnly || !video, "Vui lòng chọn ảnh sản phẩm");
      if (!cloud.isBlank() && !key.isBlank() && !secret.isBlank()) {
        Rule.require(cloud.matches("[A-Za-z0-9_-]{1,100}"), "Cloudinary cloud-name không hợp lệ");
        String ts = String.valueOf(Instant.now().getEpochSecond());
        String signature =
            HexFormat.of()
                .formatHex(
                    MessageDigest.getInstance("SHA-1")
                        .digest(
                            ("folder=pcstore&timestamp=" + ts + secret)
                                .getBytes(StandardCharsets.UTF_8)));
        var body = new LinkedMultiValueMap<String, Object>();
        body.add(
            "file",
            new ByteArrayResource(bytes) {
              @Override
              public String getFilename() {
                return "upload." + ext;
              }
            });
        body.add("api_key", key);
        body.add("timestamp", ts);
        body.add("folder", "pcstore");
        body.add("signature", signature);
        var result =
            RestClient.create()
                .post()
                .uri("https://api.cloudinary.com/v1_1/" + cloud + "/auto/upload")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(Map.class);
        String url = Objects.toString(result.get("secure_url"), "");
        Rule.require(
            url.startsWith("https://res.cloudinary.com/"), "Cloudinary không trả về URL hợp lệ");
        return new Upload(url, video ? "video" : "image");
      }
      Rule.require(demo, "Cần cấu hình Cloudinary để tải tệp ở chế độ triển khai");
      Path root = Path.of(directory).toAbsolutePath().normalize();
      Files.createDirectories(root);
      String name = UUID.randomUUID() + "." + ext;
      Files.write(root.resolve(name), bytes, StandardOpenOption.CREATE_NEW);
      return new Upload("/uploads/" + name, video ? "video" : "image");
    } catch (IllegalArgumentException e) {
      throw e;
    } catch (Exception e) {
      throw new IllegalArgumentException(
          "Không thể tải tệp. Kiểm tra cấu hình Cloudinary hoặc quyền ghi uploads.");
    }
  }

  private String extension(byte[] b) {
    if (b.length < 12) return "";
    if ((b[0] & 255) == 255 && (b[1] & 255) == 216 && (b[2] & 255) == 255) return "jpg";
    if (b[0] == (byte) 137
        && b[1] == 80
        && b[2] == 78
        && b[3] == 71
        && b[4] == 13
        && b[5] == 10
        && b[6] == 26
        && b[7] == 10) return "png";
    String s = new String(b, 0, 12, StandardCharsets.ISO_8859_1);
    if (s.startsWith("GIF87a") || s.startsWith("GIF89a")) return "gif";
    if (s.startsWith("RIFF") && s.substring(8).equals("WEBP")) return "webp";
    if (s.substring(4, 8).equals("ftyp")) return "mp4";
    if (b[0] == 26 && b[1] == 69 && (b[2] & 255) == 223 && (b[3] & 255) == 163) return "webm";
    return "";
  }
}
