package io.github.natswarchuan.config.properties;

import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties governing real-time Server-Sent Events (SSE) streaming.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
public class RealtimeStreamingProperties {

  /**
   * Master toggle for Server-Sent Events (SSE) streaming on dynamic proxy endpoints.
   */
  private boolean sseEnabled = true;

  /**
   * Interval in seconds between periodic heartbeat events sent to prevent client timeouts.
   */
  private long heartbeatSeconds = 15L;

  /**
   * Maximum allowed active emitters per entity topic to safeguard heap memory.
   */
  private int maxEmittersPerEntity = 1000;

  /**
   * Global ceiling across all entity and tenant SSE channels to bound server memory.
   */
  private int maxTotalEmitters = 10000;
}

