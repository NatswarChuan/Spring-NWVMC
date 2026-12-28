package io.github.natswarchuan.common.dto;

import java.util.Map;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object holding audit diff and event dispatch metadata for entity mutation capture.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class AuditRecordBuildRequestDto {

  /** Target entity class name. */
  private final String entityName;

  /** Target entity primary key UUID. */
  private final UUID entityId;

  /** Audit action verb ({@code CREATE}, {@code UPDATE}, {@code DELETE}). */
  private final String action;

  /** Authenticated principal performing the mutation. */
  private final String performedBy;

  /** Pre-mutation field snapshot map. */
  private final Map<String, String> beforeState;

  /** Post-mutation field snapshot map. */
  private final Map<String, String> afterState;
}
