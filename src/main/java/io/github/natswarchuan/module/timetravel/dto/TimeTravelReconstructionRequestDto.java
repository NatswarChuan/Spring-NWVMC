package io.github.natswarchuan.module.timetravel.dto;

import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying inputs for entity audit record synthesis and time-travel replay.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class TimeTravelReconstructionRequestDto {

  /** Entity primary key identifier. */
  private final UUID entityId;

  /** Entity simple class name. */
  private final String entityName;

  /** Current live entity field snapshot map. */
  private final Map<String, String> currentState;

  /** Chronological audit trail records to invert. */
  private final List<EntityAuditRecordDto> auditRecords;

  /** Target historical point-in-time instant. */
  private final Instant asOf;
}
