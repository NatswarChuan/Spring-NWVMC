package io.github.natswarchuan.module.timetravel.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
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
          CommonConstant.STR_ENTITY_ID_CANNOT_BE_NULL
      );
    }

    if (Objects.isNull(asOf)) {
      throw new TimeTravelReconstructionException(
          StandardHttpStatus.BAD_REQUEST,
          TimeTravelConstant.ERR_INVALID_TIMESTAMP_FORMAT,
          CommonConstant.STR_TARGET_AS_OF_TIMESTAMP_CANNOT_BE_NUL
      );
    }

    Instant now = Instant.now();
    if (asOf.isAfter(now)) {
      throw new TimeTravelReconstructionException(
          StandardHttpStatus.BAD_REQUEST,
          TimeTravelConstant.ERR_FUTURE_TIMESTAMP,
          CommonConstant.STR_CANNOT_TIME_TRAVEL_TO_A_FUTURE_TIMES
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
      if (CommonConstant.STR_CREATE_2.equalsIgnoreCase(record.getAction())) {
        existedAtTimestamp = false;
        reconstructed.clear();
        inverseAppliedCount++;
        break;
      }
      if (CommonConstant.STR_INSERT.equalsIgnoreCase(record.getAction())) {
        existedAtTimestamp = false;
        reconstructed.clear();
        inverseAppliedCount++;
        break;
      }

      // Rollback modification: restore oldValue for each field diff
      inverseAppliedCount += applyInverseDiffs(reconstructed, record.getFieldDiffs());
    }

    log.info(
        TimeTravelConstant.LOG_RECONSTRUCTION_COMPLETE, entityName, entityId, inverseAppliedCount);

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
   * Restores historical field values from a list of inverse field diffs.
   *
   * @param reconstructed target reconstructed field map
   * @param diffs field diff entries
   * @return number of field diffs applied
   */
  public int applyInverseDiffs(
      final Map<String, String> reconstructed, final List<EntityFieldDiffDto> diffs) {
    if (Objects.isNull(diffs)) {
      return CommonConstant.ZERO;
    }
    int count = CommonConstant.ZERO;
    for (final EntityFieldDiffDto diff : diffs) {
      final String fieldName = diff.getFieldName();
      if (Objects.nonNull(fieldName)) {
        reconstructed.put(fieldName, diff.getOldValue());
        count++;
      }
    }
    return count;
  }

  /**
   * Resolves an optional client timestamp query string to a target {@link Instant}, defaulting to
   * one second prior to the current instant when blank or omitted.
   *
   * @param timestamp optional ISO-8601 timestamp string
   * @return resolved target {@link Instant}
   */
  public Instant resolveTargetInstant(final String timestamp) {
    if (Objects.isNull(timestamp)) {
      return Instant.now().minusSeconds(CommonConstant.ONE);
    }
    final String trimmed = timestamp.trim();
    if (trimmed.isEmpty()) {
      return Instant.now().minusSeconds(CommonConstant.ONE);
    }
    return parseInstantSafe(trimmed);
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
