package io.github.natswarchuan.module.realtime.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying tenant-scoped SSE broadcast payload details.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class SseTenantBroadcastDto {

  /** Target entity simple class name. */
  private final String entityName;

  /** Target tenant identifier (nullable when global). */
  private final String tenantId;

  /** Lifecycle event action identifier. */
  private final String eventType;

  /** Sanitized event payload data. */
  private final Object data;
}
