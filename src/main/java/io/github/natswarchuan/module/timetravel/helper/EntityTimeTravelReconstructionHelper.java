package io.github.natswarchuan.module.timetravel.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.timetravel.constant.TimeTravelConstant;
import io.github.natswarchuan.module.timetravel.dto.HistoricalEntitySnapshotDto;
import io.github.natswarchuan.module.timetravel.dto.TimeTravelReconstructionRequestDto;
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

/**
 * Helper class reconstructing the exact historical state of an entity at a given timestamp by
 * inverting CDC audit trail diff entries including inclusive boundaries and DELETE tombstones.
 *
 * @author NatswarChuan
 * @version 0.1.4
 */
@AutoComponent
@RequiredArgsConstructor
@Slf4j
public final class EntityTimeTravelReconstructionHelper {

  /** Reconstructs historical field state from live state and chronological audit diffs. */
  public HistoricalEntitySnapshotDto reconstructStateAtTimestamp(
      final TimeTravelReconstructionRequestDto request) {
    final UUID entityId = request.getEntityId();
    final String entityName = request.getEntityName();
    final Instant asOf = request.getAsOf();
    log.info(TimeTravelConstant.LOG_RECONSTRUCTION_START, entityName, entityId, asOf);
    validateReconstructionInputs(entityId, asOf);

    final Map<String, String> reconstructed = new HashMap<>();
    if (Objects.nonNull(request.getCurrentState())) {
      reconstructed.putAll(request.getCurrentState());
    }
    final List<EntityAuditRecordDto> safeAudits =
        sortDescendingByTimestamp(request.getAuditRecords());
    final int[] resultStats =
        invertAuditTimeline(reconstructed, safeAudits, asOf);
    final int inverseAppliedCount = resultStats[CommonConstant.ZERO];
    final boolean existedAtTimestamp = resultStats[CommonConstant.ONE] == CommonConstant.ONE;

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

  /** Walks descending audit records and inverts diffs newer than {@code asOf}. */
  public int[] invertAuditTimeline(
      final Map<String, String> reconstructed,
      final List<EntityAuditRecordDto> safeAudits,
      final Instant asOf) {
    int inverseAppliedCount = CommonConstant.ZERO;
    boolean existedAtTimestamp = !reconstructed.isEmpty();
    for (final EntityAuditRecordDto record : safeAudits) {
      final Instant recordTime = parseInstantSafe(record.getTimestamp());
      if (!recordTime.isAfter(asOf)) {
        existedAtTimestamp = applyBoundaryTombstoneIfDelete(reconstructed, record, existedAtTimestamp);
        break;
      }
      if (isCreateAction(record.getAction())) {
        existedAtTimestamp = false;
        reconstructed.clear();
        inverseAppliedCount = inverseAppliedCount + CommonConstant.ONE;
        break;
      }
      if (isDeleteAction(record.getAction())) {
        existedAtTimestamp = true;
      }
      inverseAppliedCount =
          inverseAppliedCount + applyInverseDiffs(reconstructed, record.getFieldDiffs());
    }
    int existedFlag = CommonConstant.ZERO;
    if (existedAtTimestamp) {
      existedFlag = CommonConstant.ONE;
    }
    return new int[] {inverseAppliedCount, existedFlag};
  }

  /** Clears reconstructed state when an inclusive boundary audit record is a DELETE tombstone. */
  public boolean applyBoundaryTombstoneIfDelete(
      final Map<String, String> reconstructed,
      final EntityAuditRecordDto record,
      final boolean currentExistence) {
    if (!isDeleteAction(record.getAction())) {
      return currentExistence;
    }
    reconstructed.clear();
    return false;
  }

  /** Validates entity identifier, non-null timestamp, and non-future target time. */
  public void validateReconstructionInputs(final UUID entityId, final Instant asOf) {
    if (Objects.isNull(entityId)) {
      throw new TimeTravelReconstructionException(
          StandardHttpStatus.BAD_REQUEST,
          TimeTravelConstant.ERR_ENTITY_NOT_FOUND,
          CommonConstant.STR_ENTITY_ID_CANNOT_BE_NULL);
    }
    if (Objects.isNull(asOf)) {
      throw new TimeTravelReconstructionException(
          StandardHttpStatus.BAD_REQUEST,
          TimeTravelConstant.ERR_INVALID_TIMESTAMP_FORMAT,
          CommonConstant.STR_TARGET_AS_OF_TIMESTAMP_CANNOT_BE_NUL);
    }
    if (asOf.isAfter(Instant.now())) {
      throw new TimeTravelReconstructionException(
          StandardHttpStatus.BAD_REQUEST,
          TimeTravelConstant.ERR_FUTURE_TIMESTAMP,
          CommonConstant.STR_CANNOT_TIME_TRAVEL_TO_A_FUTURE_TIMES);
    }
  }

  /** Copies and sorts audit records descending by parsed ISO-8601 timestamp. */
  public List<EntityAuditRecordDto> sortDescendingByTimestamp(
      final List<EntityAuditRecordDto> auditRecords) {
    final List<EntityAuditRecordDto> safeAudits = new ArrayList<>();
    if (Objects.nonNull(auditRecords)) {
      safeAudits.addAll(auditRecords);
    }
    safeAudits.sort(
        (a, b) -> parseInstantSafe(b.getTimestamp()).compareTo(parseInstantSafe(a.getTimestamp())));
    return safeAudits;
  }

  /** Returns {@code true} for CREATE or INSERT audit actions. */
  public boolean isCreateAction(final String action) {
    if (CommonConstant.STR_CREATE_2.equalsIgnoreCase(action)) {
      return true;
    }
    return CommonConstant.STR_INSERT.equalsIgnoreCase(action);
  }

  /** Returns {@code true} for DELETE tombstone audit actions. */
  public boolean isDeleteAction(final String action) {
    return TimeTravelConstant.ACTION_DELETE.equalsIgnoreCase(action);
  }

  /** Restores historical field values from a list of inverse field diffs. */
  public int applyInverseDiffs(
      final Map<String, String> reconstructed, final List<EntityFieldDiffDto> diffs) {
    if (Objects.isNull(diffs)) {
      return CommonConstant.ZERO;
    }
    int count = CommonConstant.ZERO;
    for (final EntityFieldDiffDto diff : diffs) {
      final String fieldName = diff.getFieldName();
      if (Objects.isNull(fieldName)) {
        continue;
      }
      if (Objects.isNull(diff.getOldValue())) {
        reconstructed.remove(fieldName);
      } else {
        reconstructed.put(fieldName, diff.getOldValue());
      }
      count = count + CommonConstant.ONE;
    }
    return count;
  }

  /** Resolves optional ISO-8601 timestamp string or rejects malformed input with HTTP 400. */
  public Instant resolveTargetInstant(final String timestamp) {
    if (Objects.isNull(timestamp)) {
      return Instant.now().minusSeconds(CommonConstant.ONE);
    }
    final String trimmed = timestamp.trim();
    if (trimmed.isEmpty()) {
      return Instant.now().minusSeconds(CommonConstant.ONE);
    }
    try {
      return Instant.parse(trimmed);
    } catch (final DateTimeParseException ex) {
      throw new InvalidParameterException(
          TimeTravelConstant.PARAM_TIMESTAMP, TimeTravelConstant.MSG_INVALID_TIMESTAMP);
    }
  }

  /** Safely parses an ISO-8601 timestamp string into an Instant, falling back to EPOCH. */
  public Instant parseInstantSafe(final String timestampStr) {
    if (Objects.isNull(timestampStr)) {
      return Instant.EPOCH;
    }
    try {
      return Instant.parse(timestampStr);
    } catch (final DateTimeParseException ex) {
      return Instant.EPOCH;
    }
  }
}
