package io.github.natswarchuan.module.timetravel.helper;

import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.module.timetravel.constant.TimeTravelConstant;
import io.github.natswarchuan.module.timetravel.dto.HistoricalEntitySnapshotDto;
import io.github.natswarchuan.module.timetravel.exception.TimeTravelReconstructionException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper class for reconstructing the exact historical state of an entity at a given timestamp.
 * Inverts CDC audit trail diff entries to travel backward in time.
 *
 * @author NatswarChuan
 */
@AutoComponent
@RequiredArgsConstructor
@Slf4j
public final class EntityTimeTravelReconstructionHelper {

  /**
   * Reconstructs historical field state given the current live state and chronological audit diffs.
   *
   * @param entityId unique entity UUID
   * @param entityName name of entity
   * @param currentState current live key-value state of entity
   * @param auditRecords list of audit trail entries associated with entity
   * @param asOf target historical timestamp
   * @return snapshot DTO representing the reconstructed state
   */
  public HistoricalEntitySnapshotDto reconstructStateAtTimestamp(
      final UUID entityId,
      final String entityName,
      final Map<String, String> currentState,
      final List<EntityAuditRecordDto> auditRecords,
      final Instant asOf) {
    log.info(TimeTravelConstant.LOG_RECONSTRUCTION_START, entityName, entityId, asOf);

    if (Objects.isNull(entityId)) {
      throw new TimeTravelReconstructionException(
          StandardHttpStatus.BAD_REQUEST,
          TimeTravelConstant.ERR_ENTITY_NOT_FOUND,
          "Entity ID cannot be null"
      );
    }

    if (Objects.isNull(asOf)) {
      throw new TimeTravelReconstructionException(
          StandardHttpStatus.BAD_REQUEST,
          TimeTravelConstant.ERR_INVALID_TIMESTAMP_FORMAT,
          "Target asOf timestamp cannot be null"
      );
    }

    Instant now = Instant.now();
    if (asOf.isAfter(now)) {
      throw new TimeTravelReconstructionException(
          StandardHttpStatus.BAD_REQUEST,
          TimeTravelConstant.ERR_FUTURE_TIMESTAMP,
          "Cannot time-travel to a future timestamp"
      );
    }

    Map<String, String> reconstructed = new HashMap<>();
    if (Objects.nonNull(currentState)) {
      reconstructed.putAll(currentState);
    }

    List<EntityAuditRecordDto> safeAudits = new ArrayList<>();
    if (Objects.nonNull(auditRecords)) {
      safeAudits.addAll(auditRecords);
    }

    // Sort descending by timestamp to rollback modifications from present backwards to asOf
    safeAudits.sort((a, b) -> parseInstantSafe(b.getTimestamp()).compareTo(parseInstantSafe(a.getTimestamp())));

    int inverseAppliedCount = 0;
    boolean existedAtTimestamp = true;

    for (EntityAuditRecordDto record : safeAudits) {
      Instant recordTime = parseInstantSafe(record.getTimestamp());
      if (recordTime.isBefore(asOf)) {
        // Record occurred before or at asOf target, stop rolling back
        break;
      }

      // If record is CREATION and occurred after asOf, then entity did not exist yet!
      if ("CREATE".equalsIgnoreCase(record.getAction())) {
        existedAtTimestamp = false;
        reconstructed.clear();
        inverseAppliedCount++;
        break;
      }
      if ("INSERT".equalsIgnoreCase(record.getAction())) {
        existedAtTimestamp = false;
        reconstructed.clear();
        inverseAppliedCount++;
        break;
      }

      // Rollback modification: restore oldValue for each field diff
      List<EntityFieldDiffDto> diffs = record.getFieldDiffs();
      if (Objects.nonNull(diffs)) {
        for (EntityFieldDiffDto diff : diffs) {
          String fieldName = diff.getFieldName();
          String oldValue = diff.getOldValue();
          if (Objects.nonNull(fieldName)) {
            reconstructed.put(fieldName, oldValue);
            inverseAppliedCount++;
          }
        }
      }
    }

    log.info(TimeTravelConstant.LOG_RECONSTRUCTION_COMPLETE, entityName, entityId, inverseAppliedCount);

    return HistoricalEntitySnapshotDto.builder()
        .entityId(entityId)
        .entityName(entityName)
        .asOfTimestamp(asOf)
        .reconstructedFields(reconstructed)
        .appliedInverseDiffCount(inverseAppliedCount)
        .existedAtTimestamp(existedAtTimestamp)
        .build();
  }

  /**
   * Safely parses an ISO-8601 timestamp string into an Instant.
   *
   * @param timestampStr ISO-8601 string
   * @return Instant or EPOCH if invalid/null
   */
  public Instant parseInstantSafe(final String timestampStr) {
    if (Objects.isNull(timestampStr)) {
      return Instant.EPOCH;
    }
    try {
      return Instant.parse(timestampStr);
    } catch (DateTimeParseException ex) {
      return Instant.EPOCH;
    }
  }
}
