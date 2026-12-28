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
import io.github.natswarchuan.core.dto.BulkImportRowContextDto;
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
    return importJsonlWithChunkSize(
        BulkImportRowContextDto.<E>builder()
            .entityClass(entityClass).content(jsonlContent)
            .chunkSize(CommonConstant.DEFAULT_CHUNK_SIZE).deps(deps).build());
  }

  /**
   * Imports records from JSON Lines content with specified chunk size.
   *
   * @param <E> entity type
   * @param req bulk import request descriptor
   * @return {@link BatchExecutionResultDto}
   */
  public <E> BatchExecutionResultDto importJsonlWithChunkSize(final BulkImportRowContextDto<E> req) {
    final Class<E> entityClass = req.getEntityClass();
    Objects.requireNonNull(entityClass);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_IMPORT_JSONL, entityClass.getSimpleName(), req.getChunkSize());
    if (Objects.isNull(req.getContent())) {
      return buildEmptyBatchResult();
    }
    final List<String> rawLines = splitJsonlLines(req.getContent());
    if (rawLines.isEmpty()) {
      return buildEmptyBatchResult();
    }
    CsvImportSecurityGuardUtil.validateImportRowLimit(rawLines.size());
    final List<E> validEntities = new ArrayList<>();
    final List<BatchRowErrorDto> errors = new ArrayList<>();
    final BulkImportRowContextDto<E> batchCtx =
        BulkImportRowContextDto.<E>builder()
            .entityClass(entityClass).rawLines(rawLines).validEntities(validEntities)
            .parseErrors(errors).chunkSize(req.getChunkSize()).deps(req.getDeps()).build();
    parseAllJsonlLines(batchCtx);
    final BatchExecutionResultDto result = persistValidEntities(batchCtx);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_IMPORT_JSONL, entityClass.getSimpleName());
    return result;
  }

  /**
   * Parses all raw JSONL lines into valid entities or diagnostic row errors.
   *
   * @param <E> entity type
   * @param ctx batch import line-parsing context
   */
  public <E> void parseAllJsonlLines(final BulkImportRowContextDto<E> ctx) {
    int rowNumber = CommonConstant.ZERO;
    for (final String line : ctx.getRawLines()) {
      rowNumber = rowNumber + CommonConstant.ONE;
      final String trimmedLine = line.trim();
      if (isIgnorableLine(trimmedLine)) {
        continue;
      }
      processSingleJsonlRow(
          BulkImportRowContextDto.<E>builder()
              .entityClass(ctx.getEntityClass()).index(rowNumber).dataLine(trimmedLine)
              .validEntities(ctx.getValidEntities()).parseErrors(ctx.getParseErrors()).build());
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
   * @param rowCtx single JSONL row context
   */
  public <E> void processSingleJsonlRow(final BulkImportRowContextDto<E> rowCtx) {
    try {
      final JsonNode payloadNode = objectMapper.readTree(rowCtx.getDataLine());
      CsvImportSecurityGuardUtil.assertJsonlPayloadAllowed(rowCtx.getEntityClass(), payloadNode);
      rowCtx.getValidEntities().add(objectMapper.treeToValue(payloadNode, rowCtx.getEntityClass()));
    } catch (JsonProcessingException e) {
      rowCtx.getParseErrors().add(
          BatchRowErrorDto.builder()
              .rowIndex(rowCtx.getIndex()).fieldName(CommonConstant.FIELD_PAYLOAD)
              .errorCode(ErrorConstant.ERR_VALIDATION_FAILED).errorMessage(e.getOriginalMessage()).build());
    }
  }

  /**
   * Persists valid entity instances using chunked batch persistence service.
   *
   * @param <E> entity type
   * @param ctx batch persistence context
   * @return {@link BatchExecutionResultDto}
   */
  public <E> BatchExecutionResultDto persistValidEntities(final BulkImportRowContextDto<E> ctx) {
    final List<E> validEntities = ctx.getValidEntities();
    final List<BatchRowErrorDto> errors = ctx.getParseErrors();
    final int initialFailures = errors.size();
    final int totalSubmitted = validEntities.size() + initialFailures;
    if (validEntities.isEmpty()) {
      return BatchExecutionResultDto.builder()
          .totalSubmitted(totalSubmitted).totalProcessed(initialFailures)
          .successCount(CommonConstant.ZERO).failureCount(initialFailures).errors(errors).build();
    }
    CsvImportSecurityGuardUtil.injectSecurityScopesForImport(ctx.getEntityClass(), ctx.getDeps(), validEntities);
    final BatchExecutionResultDto batchResult = ctx.getDeps().getBatchProcessingService()
        .executeChunkedBatch(ctx.getEntityClass(), validEntities, ctx.getChunkSize());
    return mergeBatchExecutionResult(errors, batchResult, totalSubmitted);
  }

  /** Combines initial JSONL parse failures with chunked persistence execution counts and errors. */
  public BatchExecutionResultDto mergeBatchExecutionResult(
      final List<BatchRowErrorDto> parseErrors,
      final BatchExecutionResultDto batchResult,
      final int totalSubmitted) {
    final List<BatchRowErrorDto> combinedErrors = new ArrayList<>(parseErrors);
    if (Objects.nonNull(batchResult.getErrors())) {
      combinedErrors.addAll(batchResult.getErrors());
    }
    final int totalSuccess = batchResult.getSuccessCount();
    final int totalFailures = parseErrors.size() + batchResult.getFailureCount();
    return BatchExecutionResultDto.builder()
        .totalSubmitted(totalSubmitted)
        .totalProcessed(totalSuccess + totalFailures)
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
