package io.github.natswarchuan.module.webhook.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Parameter object encapsulating an outbound signed webhook HTTP POST dispatch invocation.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class WebhookDispatchRequestDto {

  private UUID deliveryId;
  private String endpointUrl;
  private String eventAction;
  private Instant timestamp;
  private String serializedJson;
  private String signature;
  private String secretHeader;
  private long startTimeMs;
}
