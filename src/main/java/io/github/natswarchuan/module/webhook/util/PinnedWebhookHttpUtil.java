package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto;
import io.github.natswarchuan.module.webhook.dto.WebhookTlsDispatchDto;
import java.io.IOException;
import java.io.InputStream;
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
 * Pure Java IP-pinned HTTP/1.1 webhook transport eliminating TOCTOU DNS-rebinding with strict
 * CRLF/header-injection rejection, IP-literal SNI skipping, bounded {@code 8 KiB} status-line
 * reading, HTTPS hostname verification, and zero redirect following.
 *
 * @author NatswarChuan
 * @version 0.1.5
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
        return sendOverPinnedTls(
            WebhookTlsDispatchDto.builder()
                .tcpSocket(tcpSocket)
                .host(host)
                .port(port)
                .headerBlock(httpHeaderBlock)
                .payloadBytes(payloadBytes)
                .build());
      }
      return sendAndReadStatus(tcpSocket, httpHeaderBlock, payloadBytes);
    }
  }

  /** Upgrades connected pinned TCP socket to TLS with hostname verification and non-IP SNI. */
  public static int sendOverPinnedTls(final WebhookTlsDispatchDto dispatch) throws IOException {
    final SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
    try (final SSLSocket sslSocket =
        (SSLSocket)
            factory.createSocket(
                dispatch.getTcpSocket(), dispatch.getHost(), dispatch.getPort(), true)) {
      final SSLParameters params = sslSocket.getSSLParameters();
      params.setEndpointIdentificationAlgorithm(WebhookConstant.TLS_ENDPOINT_IDENTIFICATION_HTTPS);
      if (!isRawIpLiteralHost(dispatch.getHost())) {
        params.setServerNames(List.of(new SNIHostName(dispatch.getHost())));
      }
      sslSocket.setSSLParameters(params);
      sslSocket.startHandshake();
      return sendAndReadStatus(sslSocket, dispatch.getHeaderBlock(), dispatch.getPayloadBytes());
    }
  }

  /** Returns {@code true} when {@code host} is a raw IPv4 or IPv6 literal (must omit SNI). */
  public static boolean isRawIpLiteralHost(final String host) {
    if (Objects.isNull(host)) {
      return true;
    }
    if (host.contains(CommonConstant.COLON_SEPARATOR)) {
      return true;
    }
    if (host.startsWith(WebhookConstant.IPV6_BRACKET_PREFIX)) {
      return true;
    }
    return host.matches(WebhookConstant.REGEX_IPV4_LITERAL);
  }

  /** Writes HTTP/1.1 headers and body, then reads an {@code 8 KiB}-bounded response status line. */
  public static int sendAndReadStatus(
      final Socket socket, final String headerBlock, final byte[] payloadBytes)
      throws IOException {
    final OutputStream out = socket.getOutputStream();
    out.write(headerBlock.getBytes(StandardCharsets.ISO_8859_1));
    out.write(payloadBytes);
    out.flush();
    final String statusLine = readBoundedLine(socket.getInputStream());
    if (Objects.isNull(statusLine)) {
      throw new IOException(WebhookConstant.ERR_EMPTY_HTTP_STATUS);
    }
    final String[] tokens = statusLine.trim().split(WebhookConstant.REGEX_WHITESPACE);
    if (tokens.length < CommonConstant.TWO) {
      throw new IOException(WebhookConstant.ERR_MALFORMED_HTTP_STATUS + statusLine);
    }
    return Integer.parseInt(tokens[CommonConstant.ONE]);
  }

  /** Reads at most {@code MAX_STATUS_LINE_BYTES} until CR/LF or EOF preventing slowloris OOM. */
  public static String readBoundedLine(final InputStream inputStream) throws IOException {
    final StringBuilder sb = new StringBuilder();
    int read = inputStream.read();
    while (read != CommonConstant.STREAM_EOF) {
      if (read == CommonConstant.CHAR_LF) {
        return sb.toString();
      }
      if (read != CommonConstant.CHAR_CR) {
        sb.append((char) read);
      }
      if (sb.length() >= WebhookConstant.MAX_STATUS_LINE_BYTES) {
        throw new IOException(WebhookConstant.ERR_MALFORMED_HTTP_STATUS);
      }
      read = inputStream.read();
    }
    if (sb.isEmpty()) {
      return null;
    }
    return sb.toString();
  }

  /** Rejects CR, LF, or NUL control characters to defeat HTTP request smuggling / CRLF injection. */
  public static String rejectHeaderControlChars(final String value, final String fieldName)
      throws IOException {
    if (Objects.isNull(value)) {
      return CommonConstant.EMPTY_STRING;
    }
    for (int i = CommonConstant.ZERO; i < value.length(); i++) {
      final char ch = value.charAt(i);
      if (ch == CommonConstant.CHAR_CR) {
        throw new IOException(WebhookConstant.ERR_MALFORMED_HTTP_STATUS + fieldName);
      }
      if (ch == CommonConstant.CHAR_LF) {
        throw new IOException(WebhookConstant.ERR_MALFORMED_HTTP_STATUS + fieldName);
      }
      if (ch == CommonConstant.CHAR_NUL) {
        throw new IOException(WebhookConstant.ERR_MALFORMED_HTTP_STATUS + fieldName);
      }
    }
    return value;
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

  /** Formats HTTP/1.1 POST request line and sanitized signed headers. */
  public static String buildHttp11PostHeader(
      final URI uri, final WebhookDispatchRequestDto request, final int contentLength)
      throws IOException {
    final String preamble = buildRequestLineAndBaseHeaders(uri, contentLength);
    final String signedHeaders = buildSignedWebhookHeaders(request);
    return preamble + signedHeaders + WebhookConstant.CRLF;
  }

  /** Formats sanitized HTTP/1.1 POST request line, Host, Connection, Content-Type, and length. */
  public static String buildRequestLineAndBaseHeaders(final URI uri, final int contentLength)
      throws IOException {
    final String target =
        rejectHeaderControlChars(resolveRequestTarget(uri), WebhookConstant.FIELD_TARGET);
    final String host =
        rejectHeaderControlChars(resolveHostHeader(uri), WebhookConstant.FIELD_HOST);
    return WebhookConstant.HTTP11_POST_PREFIX
        + target
        + WebhookConstant.HTTP11_SUFFIX
        + WebhookConstant.HTTP_HEADER_HOST
        + host
        + WebhookConstant.CRLF
        + WebhookConstant.HTTP_HEADER_CONNECTION_CLOSE
        + CommonConstant.STR_CONTENT_TYPE
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + WebhookConstant.MEDIA_TYPE_JSON_UTF8
        + WebhookConstant.CRLF
        + WebhookConstant.HTTP_HEADER_CONTENT_LENGTH
        + contentLength
        + WebhookConstant.CRLF;
  }

  /** Formats sanitized webhook signature, event, delivery ID, and timestamp headers. */
  public static String buildSignedWebhookHeaders(final WebhookDispatchRequestDto request)
      throws IOException {
    final String sigHeader =
        rejectHeaderControlChars(
            resolveHeaderOrDefault(request.getSecretHeader()), WebhookConstant.FIELD_SECRET_HEADER);
    final String signature =
        rejectHeaderControlChars(request.getSignature(), WebhookConstant.FIELD_SIGNATURE);
    final String eventAction =
        rejectHeaderControlChars(request.getEventAction(), WebhookConstant.FIELD_EVENT_ACTION);
    final String deliveryId =
        rejectHeaderControlChars(
            Objects.toString(request.getDeliveryId(), CommonConstant.EMPTY_STRING),
            WebhookConstant.FIELD_DELIVERY_ID);
    final String timestamp =
        rejectHeaderControlChars(
            resolveTimestamp(request.getTimestamp()), WebhookConstant.FIELD_TIMESTAMP);
    return sigHeader
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + signature
        + WebhookConstant.CRLF
        + WebhookConstant.HEADER_WEBHOOK_EVENT
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + eventAction
        + WebhookConstant.CRLF
        + WebhookConstant.HEADER_WEBHOOK_DELIVERY_ID
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + deliveryId
        + WebhookConstant.CRLF
        + WebhookConstant.HEADER_WEBHOOK_TIMESTAMP
        + WebhookConstant.HTTP_HEADER_KV_SEP
        + timestamp
        + WebhookConstant.CRLF;
  }

  /** Returns normalized request target path including optional query string. */
  public static String resolveRequestTarget(final URI uri) {
    final String target = resolveNonEmptyRawPath(uri.getRawPath());
    if (Objects.nonNull(uri.getRawQuery())) {
      return target + CommonConstant.STR_SYMBOL_20 + uri.getRawQuery();
    }
    return target;
  }

  /** Returns non-empty URI path or root slash {@code /}. */
  public static String resolveNonEmptyRawPath(final String rawPath) {
    if (Objects.isNull(rawPath)) {
      return CommonConstant.SLASH_SEPARATOR;
    }
    if (rawPath.isEmpty()) {
      return CommonConstant.SLASH_SEPARATOR;
    }
    return rawPath;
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
