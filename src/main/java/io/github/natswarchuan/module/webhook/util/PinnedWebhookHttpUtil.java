package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Pure Java IP-pinned HTTP/1.1 webhook transport eliminating TOCTOU DNS-rebinding by opening TCP
 * and TLS sockets directly against the single DNS-validated {@link InetAddress} with strict SNI
 * and HTTPS hostname verification and zero redirect following.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class PinnedWebhookHttpUtil {

  private PinnedWebhookHttpUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Executes a single signed HTTP/1.1 POST request pinned to {@code pinnedAddress}. */
  public static int executePinnedPost(
      final URI uri, final InetAddress pinnedAddress, final WebhookDispatchRequestDto request)
      throws IOException {
    final String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
    final boolean useTls = Objects.equals(scheme, WebhookConstant.SCHEME_HTTPS);
    final int port = resolvePort(uri, useTls);
    final String host = uri.getHost();
    final byte[] payloadBytes = request.getSerializedJson().getBytes(StandardCharsets.UTF_8);
    final String httpHeaderBlock = buildHttp11PostHeader(uri, request, payloadBytes.length);

    try (final Socket tcpSocket = new Socket()) {
      tcpSocket.connect(
          new InetSocketAddress(pinnedAddress, port), WebhookConstant.DEFAULT_WEBHOOK_TIMEOUT_MS);
      tcpSocket.setSoTimeout(WebhookConstant.DEFAULT_WEBHOOK_TIMEOUT_MS);
      if (useTls) {
        return sendOverPinnedTls(tcpSocket, host, port, httpHeaderBlock, payloadBytes);
      }
      return sendAndReadStatus(tcpSocket, httpHeaderBlock, payloadBytes);
    }
  }

  /** Upgrades an already connected pinned TCP socket to TLS with SNI and hostname verification. */
  public static int sendOverPinnedTls(
      final Socket tcpSocket,
      final String host,
      final int port,
      final String headerBlock,
      final byte[] payloadBytes)
      throws IOException {
    final SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
    try (final SSLSocket sslSocket =
        (SSLSocket) factory.createSocket(tcpSocket, host, port, true)) {
      final SSLParameters params = sslSocket.getSSLParameters();
      params.setEndpointIdentificationAlgorithm(WebhookConstant.TLS_ENDPOINT_IDENTIFICATION_HTTPS);
      params.setServerNames(List.of(new SNIHostName(host)));
      sslSocket.setSSLParameters(params);
      sslSocket.startHandshake();
      return sendAndReadStatus(sslSocket, headerBlock, payloadBytes);
    }
  }

  /** Writes HTTP/1.1 headers and body, then parses the status code from the response status line. */
  public static int sendAndReadStatus(
      final Socket socket, final String headerBlock, final byte[] payloadBytes)
      throws IOException {
    final OutputStream out = socket.getOutputStream();
    out.write(headerBlock.getBytes(StandardCharsets.ISO_8859_1));
    out.write(payloadBytes);
    out.flush();
    final BufferedReader reader =
        new BufferedReader(
            new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
    final String statusLine = reader.readLine();
    if (Objects.isNull(statusLine)) {
      throw new IOException(WebhookConstant.ERR_EMPTY_HTTP_STATUS);
    }
    final String[] tokens = statusLine.trim().split(WebhookConstant.REGEX_WHITESPACE);
    if (tokens.length < CommonConstant.TWO) {
      throw new IOException(WebhookConstant.ERR_MALFORMED_HTTP_STATUS + statusLine);
    }
    return Integer.parseInt(tokens[CommonConstant.ONE]);
  }

  /** Resolves explicit URI port or standard default port ({@code 443} HTTPS, {@code 80} HTTP). */
  public static int resolvePort(final URI uri, final boolean useTls) {
    if (uri.getPort() > CommonConstant.ZERO) {
      return uri.getPort();
    }
    if (useTls) {
      return WebhookConstant.DEFAULT_HTTPS_PORT;
    }
    return WebhookConstant.DEFAULT_HTTP_PORT;
  }

  /** Formats HTTP/1.1 POST request line and signed headers without redirecting or pooling. */
  public static String buildHttp11PostHeader(
      final URI uri, final WebhookDispatchRequestDto request, final int contentLength) {
    final String sigHeader = resolveHeaderOrDefault(request.getSecretHeader());
    final String timestamp = resolveTimestamp(request.getTimestamp());
    return WebhookConstant.HTTP11_POST_PREFIX
        + resolveRequestTarget(uri)
        + WebhookConstant.HTTP11_SUFFIX
        + WebhookConstant.HTTP_HEADER_HOST
        + resolveHostHeader(uri)
        + WebhookConstant.CRLF
        + WebhookConstant.HTTP_HEADER_CONNECTION_CLOSE
        + CommonConstant.STR_CONTENT_TYPE
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + WebhookConstant.MEDIA_TYPE_JSON_UTF8
        + WebhookConstant.CRLF
        + WebhookConstant.HTTP_HEADER_CONTENT_LENGTH
        + contentLength
        + WebhookConstant.CRLF
        + sigHeader
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + request.getSignature()
        + WebhookConstant.CRLF
        + WebhookConstant.HEADER_WEBHOOK_EVENT
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + request.getEventAction()
        + WebhookConstant.CRLF
        + WebhookConstant.HEADER_WEBHOOK_DELIVERY_ID
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + request.getDeliveryId()
        + WebhookConstant.CRLF
        + WebhookConstant.HEADER_WEBHOOK_TIMESTAMP
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + timestamp
        + WebhookConstant.CRLF
        + WebhookConstant.CRLF;
  }

  /** Returns normalized request target path including optional query string. */
  public static String resolveRequestTarget(final URI uri) {
    final String rawPath = uri.getRawPath();
    String target = CommonConstant.SLASH_SEPARATOR;
    if (Objects.nonNull(rawPath)) {
      if (!rawPath.isEmpty()) {
        target = rawPath;
      }
    }
    if (Objects.nonNull(uri.getRawQuery())) {
      return target + CommonConstant.STR_SYMBOL_20 + uri.getRawQuery();
    }
    return target;
  }

  /** Formats HTTP Host header including non-default port numbers when specified. */
  public static String resolveHostHeader(final URI uri) {
    if (uri.getPort() > CommonConstant.ZERO) {
      return uri.getHost() + CommonConstant.COLON_SEPARATOR + uri.getPort();
    }
    return uri.getHost();
  }

  /** Resolves explicit custom signature header name or default {@code X-Webhook-Signature}. */
  public static String resolveHeaderOrDefault(final String customHeader) {
    if (Objects.isNull(customHeader)) {
      return WebhookConstant.HEADER_WEBHOOK_SIGNATURE;
    }
    final String trimmed = customHeader.trim();
    if (trimmed.isEmpty()) {
      return WebhookConstant.HEADER_WEBHOOK_SIGNATURE;
    }
    return trimmed;
  }

  /** Formats timestamp header safely as ISO-8601 UTC string. */
  public static String resolveTimestamp(final Instant timestamp) {
    if (Objects.nonNull(timestamp)) {
      return timestamp.toString();
    }
    return Instant.now().toString();
  }
}
