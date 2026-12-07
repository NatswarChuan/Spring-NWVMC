package io.github.natswarchuan.module.storage.provider;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import lombok.Setter;

/**
 * Top-level embedded HTTP handler simulating an S3-compatible object store for integration testing
 * of SigV4 signed {@code PUT}, {@code GET}, {@code HEAD}, and {@code DELETE} operations.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Getter
@Setter
public class InMemoryS3MockHandler implements HttpHandler {

  private final Map<String, byte[]> store = new ConcurrentHashMap<>();
  private volatile int forcedErrorStatus;
  private volatile String lastQuery;
  private volatile String lastMethod;

  @Override
  public void handle(final HttpExchange exchange) throws IOException {
    final String method = exchange.getRequestMethod();
    final String path = exchange.getRequestURI().getPath();
    this.lastMethod = method;
    this.lastQuery = exchange.getRequestURI().getRawQuery();
    if (forcedErrorStatus > 0) {
      exchange.sendResponseHeaders(forcedErrorStatus, -1);
      exchange.close();
      return;
    }
    if ("PUT".equalsIgnoreCase(method)) {
      try (InputStream in = exchange.getRequestBody()) {
        store.put(path, in.readAllBytes());
      }
      exchange.sendResponseHeaders(200, -1);
      exchange.close();
      return;
    }
    if ("GET".equalsIgnoreCase(method)) {
      final byte[] data = store.get(path);
      if (Objects.isNull(data)) {
        exchange.sendResponseHeaders(404, -1);
        exchange.close();
        return;
      }
      exchange.sendResponseHeaders(200, data.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(data);
      }
      return;
    }
    if ("HEAD".equalsIgnoreCase(method)) {
      final byte[] data = store.get(path);
      if (Objects.isNull(data)) {
        exchange.sendResponseHeaders(404, -1);
        exchange.close();
        return;
      }
      exchange.getResponseHeaders().set("Content-Type", "application/octet-stream");
      exchange.getResponseHeaders().set("Content-Length", String.valueOf(data.length));
      exchange.sendResponseHeaders(200, -1);
      exchange.close();
      return;
    }
    if ("DELETE".equalsIgnoreCase(method)) {
      final byte[] removed = store.remove(path);
      final int status;
      if (Objects.isNull(removed)) {
        status = 404;
      } else {
        status = 204;
      }
      exchange.sendResponseHeaders(status, -1);
      exchange.close();
      return;
    }
    exchange.sendResponseHeaders(405, -1);
    exchange.close();
  }
}
