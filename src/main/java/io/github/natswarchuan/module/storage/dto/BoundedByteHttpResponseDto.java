package io.github.natswarchuan.module.storage.dto;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import javax.net.ssl.SSLSession;

/**
 * Lightweight immutable {@link HttpResponse} wrapper pairing response metadata with a size-bounded
 * byte payload read from a streaming HTTP body.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public final class BoundedByteHttpResponseDto implements HttpResponse<byte[]> {

  private final HttpResponse<?> source;
  private final byte[] payload;

  /** Constructs a bounded byte response inheriting status and headers from {@code source}. */
  public BoundedByteHttpResponseDto(final HttpResponse<?> source, final byte[] payload) {
    this.source = source;
    this.payload = payload;
  }

  /** {@inheritDoc} */
  @Override
  public int statusCode() {
    return source.statusCode();
  }

  /** {@inheritDoc} */
  @Override
  public HttpRequest request() {
    return source.request();
  }

  /** {@inheritDoc} */
  @Override
  public Optional<HttpResponse<byte[]>> previousResponse() {
    return Optional.empty();
  }

  /** {@inheritDoc} */
  @Override
  public HttpHeaders headers() {
    return source.headers();
  }

  /** {@inheritDoc} */
  @Override
  public byte[] body() {
    return payload;
  }

  /** {@inheritDoc} */
  @Override
  public Optional<SSLSession> sslSession() {
    return source.sslSession();
  }

  /** {@inheritDoc} */
  @Override
  public URI uri() {
    return source.uri();
  }

  /** {@inheritDoc} */
  @Override
  public HttpClient.Version version() {
    return source.version();
  }
}
