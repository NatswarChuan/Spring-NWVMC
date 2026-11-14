package io.github.natswarchuan.module.webhook.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object representing a registered webhook subscriber.
 *
 * @author NatswarChuan
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class WebhookSubscriptionDto {

  /**
   * Unique subscription ID.
   */
  private UUID subscriptionId;

  /**
   * The destination endpoint URL where webhooks will be posted via HTTP POST.
   */
  private String endpointUrl;

  /**
   * Shared secret key used for HMAC-SHA256 signature computation.
   */
  private String secretKey;

  /**
   * The target entity name to subscribe to, or "*" for all entities.
   */
  private String targetEntity;

  /**
   * The list of subscribed event actions (e.g. ["CREATED", "STATE_CHANGED"]).
   */
  private List<String> subscribedEvents;

  /**
   * Whether the subscription is active.
   */
  private boolean active;

  /**
   * Instant when the subscription was registered.
   */
  private Instant createdAt;
}

