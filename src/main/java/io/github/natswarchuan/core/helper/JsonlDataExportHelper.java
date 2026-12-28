package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.io.IOException;
import java.io.Writer;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.security.util.FieldDetachedCopyUtil;

/**
 * Bulk JSON Lines (JSONL / NDJSON) export helper offering both bounded {@code String} HTTP
 * responses and keyset-streamed {@link Writer} overloads (flushing/clearing each persistence page).
 *
 * <p>Strictly conforms to Zero Hard-Code, Zero Private Method, and Flat Guard Clause rules.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class JsonlDataExportHelper {

  private final ObjectMapper objectMapper;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final EntityCloneSnapshotHelper cloneSnapshotHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /**
   * Backward-compatible constructor for tests without clone/masking wiring.
   *
   * @param objectMapper host JSON serializer
   * @param jpaExecutionHelper JPA execution helper
   */
  public JsonlDataExportHelper(
      final ObjectMapper objectMapper, final DynamicJpaExecutionHelper jpaExecutionHelper) {
    this(objectMapper, jpaExecutionHelper, null, null);
  }

  /**
   * Primary DI constructor cloning and applying field-level masking before JSONL streaming.
   *
   * @param objectMapper host JSON serializer
   * @param jpaExecutionHelper JPA execution helper
   * @param cloneSnapshotHelper detached shallow-clone helper
   * @param fieldSecurityMaskingHelper field-level security masking helper
   */
  public JsonlDataExportHelper(
      final ObjectMapper objectMapper,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final EntityCloneSnapshotHelper cloneSnapshotHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.objectMapper = objectMapper;
    this.jpaExecutionHelper = jpaExecutionHelper;
    this.cloneSnapshotHelper = cloneSnapshotHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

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
   * Streams JSON Lines export directly to a {@link Writer} without accumulating full output in RAM.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param queryRequest dynamic filter and sorting parameters
   * @param writer target output writer
   * @throws IOException when writing fails
   */
  public <E> void executeJsonlExport(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest,
      final Writer writer)
      throws IOException {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    Objects.requireNonNull(writer);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_EXPORT_JSONL,
        entityClass.getSimpleName(),
        queryRequest.getSortField());
    final int pageSize =
        Math.max(CommonConstant.ONE, Math.min(CommonConstant.DEFAULT_CHUNK_SIZE, CommonConstant.MAX_PAGE_SIZE));
    String cursor = null;
    boolean hasMore = true;
    while (hasMore) {
      final DynamicQueryRequestDto pageReq =
          queryRequest.toBuilder()
              .sortField(CommonConstant.FIELD_ID)
              .sortDirection(CommonConstant.SORT_ASC)
              .size(pageSize)
              .afterCursorId(cursor)
              .build();
      final io.github.natswarchuan.common.response.PageResponse<E> slice =
          jpaExecutionHelper.executeKeysetQuery(entityClass, pageReq);
      writeRecordsToJsonlWriter(slice.getContent(), writer);
      writer.flush();
      jpaExecutionHelper.clearPersistenceContext();
      hasMore = slice.isHasNext();
      cursor = slice.getNextCursorId();
      if (Objects.isNull(cursor)) {
        hasMore = false;
      }
    }
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_EXPORT_JSONL,
        entityClass.getSimpleName());
  }

  /** Writes non-null records as newline-delimited JSON rows to {@code writer}. */
  public <E> void writeRecordsToJsonlWriter(final List<E> records, final Writer writer)
      throws IOException {
    if (Objects.isNull(records)) {
      return;
    }
    for (final E record : records) {
      writeSingleJsonlRecord(record, writer);
    }
  }

  /** Serializes and writes a single non-null record line when JSON output is non-empty. */
  public <E> void writeSingleJsonlRecord(final E record, final Writer writer) throws IOException {
    if (Objects.isNull(record)) {
      return;
    }
    final String json = serializeObjectToJson(sanitizeRecordForExport(record));
    if (json.isEmpty()) {
      return;
    }
    writer.write(json);
    writer.write(CommonConstant.NEW_LINE);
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
    final E safeRecord = sanitizeRecordForExport(record);
    final String jsonString = serializeObjectToJson(safeRecord);
    if (jsonString.isEmpty()) {
      return;
    }
    jsonlBuilder.append(jsonString).append(CommonConstant.NEW_LINE);
  }

  /**
   * Detaches/clones and masks sensitive attributes before JSON serialization so live entities are
   * never mutated in memory or database.
   *
   * @param <E> entity type
   * @param record raw entity record
   * @return sanitized clone ready for serialization
   */
  public <E> E sanitizeRecordForExport(final E record) {
    E candidate = record;
    if (Objects.nonNull(cloneSnapshotHelper)) {
      candidate = cloneSnapshotHelper.createDetachedShallowCopy(record);
    } else {
      candidate = FieldDetachedCopyUtil.createDetachedCopy(record);
    }
    if (Objects.nonNull(fieldSecurityMaskingHelper)) {
      candidate = fieldSecurityMaskingHelper.applyMasking(candidate);
    }
    return candidate;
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
      throw new io.github.natswarchuan.exception.ProxyInvocationException(
          target.getClass().getSimpleName(), ex);
    }
  }
}
