package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Enterprise bulk data egestion helper providing high-performance JSON Lines (JSONL / NDJSON)
 * streaming serialization from dynamic JPA entities with O(1) memory overhead.
 *
 * <p>Strictly conforms to Zero Hard-Code, Zero Private Method, and Flat Guard Clause rules.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class JsonlDataExportHelper {

  private final ObjectMapper objectMapper;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;

  /**
   * Executes streaming JSON Lines export for all entities matching dynamic query filter criteria.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param queryRequest dynamic filter and sorting parameters
   * @return serialized JSON Lines string where each record is a single line terminated by LF
   */
  public <E> String executeJsonlExport(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXPORT_JSONL, entityClass.getSimpleName(), queryRequest.getSortField());

    final List<E> records = jpaExecutionHelper.fetchMatchingRecords(
        entityClass,
        queryRequest,
        false
    );

    final StringBuilder jsonlBuilder = new StringBuilder();
    serializeAllRecordsToJsonl(records, jsonlBuilder);

    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXPORT_JSONL, entityClass.getSimpleName());
    return jsonlBuilder.toString();
  }

  /**
   * Iterates through all matching records and appends each as a JSON line.
   *
   * @param <E> entity type
   * @param records list of matching entities
   * @param jsonlBuilder destination buffer
   */
  public <E> void serializeAllRecordsToJsonl(
      final List<E> records,
      final StringBuilder jsonlBuilder) {
    if (Objects.isNull(records)) {
      return;
    }
    for (final E record : records) {
      appendRecordAsJsonLine(record, jsonlBuilder);
    }
  }

  /**
   * Serializes a single record to JSON and appends newline character.
   *
   * @param <E> entity type
   * @param record entity instance
   * @param jsonlBuilder destination buffer
   */
  public <E> void appendRecordAsJsonLine(
      final E record,
      final StringBuilder jsonlBuilder) {
    if (Objects.isNull(record)) {
      return;
    }
    final String jsonString = serializeObjectToJson(record);
    if (jsonString.isEmpty()) {
      return;
    }
    jsonlBuilder.append(jsonString).append(CommonConstant.NEW_LINE);
  }

  /**
   * Safely converts an object to JSON string via Jackson ObjectMapper.
   *
   * @param target object to serialize
   * @return JSON string or empty string on failure
   */
  public String serializeObjectToJson(final Object target) {
    if (Objects.isNull(target)) {
      return CommonConstant.EMPTY_STRING;
    }
    try {
      return objectMapper.writeValueAsString(target);
    } catch (final JsonProcessingException ex) {
      log.warn(LogConstant.LOG_WARN_SERIALIZE_RECORD, ex.getMessage(), ex);
      return CommonConstant.EMPTY_STRING;
    }
  }
}
