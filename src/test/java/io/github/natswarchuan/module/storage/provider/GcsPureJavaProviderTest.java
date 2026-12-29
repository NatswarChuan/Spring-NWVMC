package io.github.natswarchuan.module.storage.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * End-to-end pure-Java unit test exercising {@link GoogleCloudStorageProvider}, OAuth2 JWT-bearer
 * exchange, JSON API v1 object lifecycle, and GCS V4 RSA-SHA256 signed URLs against an ephemeral
 * JDK {@link HttpServer}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class GcsPureJavaProviderTest {

  @Test
  public void testGcsLifecycleAndV4SignedUrlAgainstLocalHttpServer() throws Exception {
    final AtomicReference<byte[]> storedBytes = new AtomicReference<>(new byte[0]);
    final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    final int port = server.getAddress().getPort();
    server.createContext("/token", GcsPureJavaProviderTest::handleTokenRequest);
    server.createContext(
        "/upload/storage/v1/b/test-bucket/o",
        ex -> {
          storedBytes.set(ex.getRequestBody().readAllBytes());
          sendJson(ex, 200, "{\"name\":\"obj\",\"size\":\"" + storedBytes.get().length + "\"}");
        });
    server.createContext(
        "/storage/v1/b/test-bucket/o/",
        ex -> handleObjectRequest(ex, storedBytes));
    server.start();

    final Path keyFile = Files.createTempFile("gcs-sa-test", ".json");
    try {
      final KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
      kpg.initialize(2048);
      final KeyPair kp = kpg.generateKeyPair();
      final String pem =
          "-----BEGIN PRIVATE KEY-----\\n"
              + Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded())
              + "\\n-----END PRIVATE KEY-----";
      final String saJson =
          "{\"client_email\":\"bot@test.iam.gserviceaccount.com\",\"private_key\":\""
              + pem
              + "\",\"token_uri\":\"http://127.0.0.1:"
              + port
              + "/token\"}";
      Files.writeString(keyFile, saJson, StandardCharsets.UTF_8);

      final FileStorageProperties props = new FileStorageProperties();
      props.getGcs().setBucketName("test-bucket");
      props.getGcs().setCredentialsPath(keyFile.toString());
      props.getGcs().setEndpointBaseUrl("http://127.0.0.1:" + port);
      props.getGcs().setTokenUriOverride("http://127.0.0.1:" + port + "/token");
      final GoogleCloudStorageProvider provider = new GoogleCloudStorageProvider(props);

      final byte[] payload = "hello-gcs-017".getBytes(StandardCharsets.UTF_8);
      final FileUploadResultDto up =
          provider.upload(
              FileUploadRequestDto.builder()
                  .originalFileName("doc.txt")
                  .contentType("text/plain")
                  .contentBytes(payload)
                  .sizeBytes(payload.length)
                  .build());
      assertThat(up.getProvider()).isEqualTo("GCS");
      assertThat(provider.exists(up.getFileId())).isTrue();

      final FileDownloadDto down = provider.download(up.getFileId());
      assertThat(new String(down.getContentBytes(), StandardCharsets.UTF_8))
          .isEqualTo("hello-gcs-017");

      final FileMetadataDto meta = provider.getMetadata(up.getFileId());
      assertThat(meta.getContentType()).isEqualTo("text/plain");
      assertThat(meta.getSizeBytes()).isEqualTo(payload.length);

      final PresignedUrlResponseDto signed =
          provider.generatePresignedUrl(
              PresignedUrlRequestDto.builder()
                  .fileIdentifier(up.getFileId())
                  .httpMethod("GET")
                  .expirationSeconds(600L)
                  .build());
      assertThat(signed.getPresignedUrl())
          .contains("X-Goog-Algorithm=GOOG4-RSA-SHA256")
          .contains("X-Goog-Signature=");

      assertThat(provider.delete(up.getFileId()).isDeleted()).isTrue();
    } finally {
      server.stop(0);
      Files.deleteIfExists(keyFile);
    }
  }

  @Test
  public void testCanonicalObjectPathPercentEncodesSpecialCharactersPerSegment() {
    final FileStorageProperties props = new FileStorageProperties();
    props.getGcs().setBucketName("test-bucket");
    final String encoded =
        io.github.natswarchuan.module.storage.util.GcsHttpTransportUtil.buildCanonicalObjectPath(
            props.getGcs(), "tenant a/file+1#v2~ok.txt");
    assertThat(encoded).isEqualTo("/test-bucket/tenant%20a/file%2B1%23v2~ok.txt");
  }

  public static void handleTokenRequest(final HttpExchange ex) throws IOException {
    sendJson(ex, 200, "{\"access_token\":\"stub-oauth-token\",\"expires_in\":3600}");
  }

  public static void handleObjectRequest(
      final HttpExchange ex, final AtomicReference<byte[]> storedBytes) throws IOException {
    final String method = ex.getRequestMethod();
    final String query = ex.getRequestURI().getQuery();
    if ("DELETE".equals(method)) {
      storedBytes.set(new byte[0]);
      ex.sendResponseHeaders(204, -1);
      ex.close();
      return;
    }
    if (java.util.Objects.nonNull(query)) {
      if (query.contains("alt=media")) {
        final byte[] body = storedBytes.get();
        ex.getResponseHeaders().set("Content-Type", "text/plain");
        ex.sendResponseHeaders(200, body.length);
        try (OutputStream os = ex.getResponseBody()) {
          os.write(body);
        }
        return;
      }
    }
    sendJson(
        ex,
        200,
        "{\"name\":\"doc.txt\",\"contentType\":\"text/plain\",\"size\":\""
            + storedBytes.get().length
            + "\"}");
  }

  public static void sendJson(final HttpExchange ex, final int status, final String json)
      throws IOException {
    final byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", "application/json");
    ex.sendResponseHeaders(status, bytes.length);
    try (OutputStream os = ex.getResponseBody()) {
      os.write(bytes);
    }
  }

  @Test
  public void testFailClosedWhenCredentialsMissing() {
    final FileStorageProperties empty = new FileStorageProperties();
    final GoogleCloudStorageProvider provider = new GoogleCloudStorageProvider(empty);
    assertThatThrownBy(() -> provider.resolveAccountOrThrow())
        .isInstanceOf(StorageConfigurationException.class);
  }
}
