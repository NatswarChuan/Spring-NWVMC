package io.github.natswarchuan.module.webhook.dto;

import java.net.Socket;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying pinned TCP socket and TLS payload details for webhook HTTPS delivery.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class WebhookTlsDispatchDto {

  /** Connected TCP socket already pinned to the validated destination IP. */
  private final Socket tcpSocket;

  /** Target hostname used for SNI (when non-IP) and TLS certificate verification. */
  private final String host;

  /** Target TCP port number. */
  private final int port;

  /** Sanitized HTTP/1.1 POST header block ending with CRLFCRLF. */
  private final String headerBlock;

  /** Serialized UTF-8 JSON request body bytes. */
  private final byte[] payloadBytes;
}
