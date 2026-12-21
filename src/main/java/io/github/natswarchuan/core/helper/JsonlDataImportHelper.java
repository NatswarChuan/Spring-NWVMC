package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.common.util.ControllerProxyContextUtil;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.util.CsvImportSecurityGuardUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Enterprise bulk data ingestion helper providing high-performance JSON Lines (JSONL / NDJSON)
 * stream parsing, row deserialization, diagnostic error collection, and chunked database persistence.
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
public final class JsonlDataImportHelper {

  private final ObjectMapper objectMapper;

  /**
   * Imports records from JSON Lines content using default chunk size.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param jsonlContent raw JSON Lines content
   * @param deps bundled dependencies
   * @return {@link BatchExecutionResultDto}
   */
  public <E> BatchExecutionResultDto importJsonl(
      final Class<E> entityClass,
      final String jsonlContent,
      final ProxyInvocationDependenciesHelper deps) {
    return importJsonlWithChunkSize(entityClass, jsonlContent, CommonConstant.DEFAULT_CHUNK_SIZE, deps);
  }

  /**
   * Imports records from JSON Lines content with specified chunk size.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param jsonlContent raw JSON Lines content
   * @param chunkSize chunk size for persistence
   * @param deps bundled dependencies
   * @return {@link BatchExecutionResultDto}
   */
  public <E> BatchExecutionResultDto importJsonlWithChunkSize(
      final Class<E> entityClass,
      final String jsonlContent,
      final int chunkSize,
      final ProxyInvocationDependenciesHelper deps) {
    Objects.requireNonNull(entityClass);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_IMPORT_JSONL, entityClass.getSimpleName(), chunkSize);

    if (Objects.isNull(jsonlContent)) {
      return buildEmptyBatchResult();
    }
    final List<String> rawLines = splitJsonlLines(jsonlContent);
    if (rawLines.isEmpty()) {
      return buildEmptyBatchResult();
    }
    CsvImportSecurityGuardUtil.validateImportRowLimit(rawLines.size());

    final List<E> validEntities = new ArrayList<>();
    final List<BatchRowErrorDto> errors = new ArrayList<>();

    parseAllJsonlLines(entityClass, rawLines, validEntities, errors);

    final BatchExecutionResultDto result = persistValidEntities(entityClass, validEntities, errors, chunkSize, deps);

    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_IMPORT_JSONL, entityClass.getSimpleName());
    return result;
  }

  /**
   * Parses all raw JSONL lines into valid entities or diagnostic row errors.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param rawLines list of raw lines
   * @param validEntities destination list for valid instances
   * @param errors destination list for row errors
   */
  public <E> void parseAllJsonlLines(
      final Class<E> entityClass,
      final List<String> rawLines,
      final List<E> validEntities,
      final List<BatchRowErrorDto> errors) {
    int rowNumber = CommonConstant.ZERO;
    for (final String line : rawLines) {
      rowNumber = rowNumber + CommonConstant.ONE;
      final String trimmedLine = line.trim();
      if (isIgnorableLine(trimmedLine)) {
        continue;
      }
      processSingleJsonlRow(entityClass, rowNumber, trimmedLine, validEntities, errors);
    }
  }

  /**
   * Determines if a raw line should be skipped (empty or comment).
   *
   * @param trimmedLine trimmed line string
   * @return {@code true} if line is ignorable
   */
  public boolean isIgnorableLine(final String trimmedLine) {
    if (trimmedLine.isEmpty()) {
      return true;
    }
    return trimmedLine.startsWith(CommonConstant.HASH_SYMBOL);
  }

  /**
   * Deserializes and processes a single JSON line row.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param rowNumber current line row index
   * @param line JSON line payload
   * @param validEntities destination valid list
   * @param errors destination errors list
   */
  public <E> void processSingleJsonlRow(
      final Class<E> entityClass,
      final int rowNumber,
      final String line,
      final List<E> validEntities,
      final List<BatchRowErrorDto> errors) {
    try {
      final JsonNode payloadNode = objectMapper.readTree(line);
      CsvImportSecurityGuardUtil.assertJsonlPayloadAllowed(entityClass, payloadNode);
      final E entity = objectMapper.treeToValue(payloadNode, entityClass);
      validEntities.add(entity);
    } catch (JsonProcessingException e) {
      final BatchRowErrorDto errorDto = BatchRowErrorDto.builder()
          .rowIndex(rowNumber)
          .fieldName(CommonConstant.FIELD_PAYLOAD)
          .errorCode(ErrorConstant.ERR_VALIDATION_FAILED)
          .errorMessage(e.getOriginalMessage())
          .build();
      errors.add(errorDto);
    }
  }

  /**
   * Persists valid entity instances using chunked batch persistence service.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param validEntities list of parsed entities
   * @param errors list of initial parse errors
   * @param chunkSize batch chunk size
   * @param deps bundled dependencies
   * @return {@link BatchExecutionResultDto}
   */
  public <E> BatchExecutionResultDto persistValidEntities(
      final Class<E> entityClass,
      final List<E> validEntities,
      final List<BatchRowErrorDto> errors,
      final int chunkSize,
      final ProxyInvocationDependenciesHelper deps) {
    final int initialFailures = errors.size();
    final int validCount = validEntities.size();
    final int totalSubmitted = validCount + initialFailures;

    if (validEntities.isEmpty()) {
      return BatchExecutionResultDto.builder()
          .totalSubmitted(totalSubmitted)
          .totalProcessed(initialFailures)
          .successCount(CommonConstant.ZERO)
          .failureCount(initialFailures)
          .errors(errors)
          .build();
    }

    ControllerProxyContextUtil.injectTenantIdForListIfPresent(deps, validEntities);
    CsvImportSecurityGuardUtil.injectOwnerFieldForListIfActive(entityClass, deps, validEntities);
    final BatchExecutionResultDto batchResult = deps.getBatchProcessingService()
        .executeChunkedBatch(entityClass, validEntities, chunkSize);

    final List<BatchRowErrorDto> combinedErrors = new ArrayList<>(errors);
    if (Objects.nonNull(batchResult.getErrors())) {
      combinedErrors.addAll(batchResult.getErrors());
    }

    final int totalSuccess = batchResult.getSuccessCount();
    final int totalFailures = initialFailures + batchResult.getFailureCount();
    final int totalProcessed = totalSuccess + totalFailures;

    return BatchExecutionResultDto.builder()
        .totalSubmitted(totalSubmitted)
        .totalProcessed(totalProcessed)
        .successCount(totalSuccess)
        .failureCount(totalFailures)
        .errors(combinedErrors)
        .build();
  }

  /**
   * Splits raw JSON Lines string by CRLF or LF delimiters.
   *
   * @param content raw text content
   * @return list of line strings
   */
  public List<String> splitJsonlLines(final String content) {
    final List<String> result = new ArrayList<>();
    if (Objects.isNull(content)) {
      return result;
    }
    final String[] lines = content.split(CommonConstant.REGEX_SPLIT_LINES);
    for (final String line : lines) {
      result.add(line);
    }
    return result;
  }

  /**
   * Builds an empty batch execution result.
   *
   * @return empty {@link BatchExecutionResultDto}
   */
  public BatchExecutionResultDto buildEmptyBatchResult() {
    return BatchExecutionResultDto.builder()
        .totalSubmitted(CommonConstant.ZERO)
        .totalProcessed(CommonConstant.ZERO)
        .successCount(CommonConstant.ZERO)
        .failureCount(CommonConstant.ZERO)
        .errors(List.of())
        .build();
  }
}
