package io.github.natswarchuan.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable snapshot capturing tenant, datasource routing, MDC {@code traceId}, and Spring
 * {@code SecurityContext} across Java 21 Virtual Thread boundaries.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class VirtualThreadContextSnapshotDto {

  private String tenantId;
  private String datasourceKey;
  private String traceId;
  private Object securityContext;
}
