package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.common.util.ControllerProxyContextUtil;
import io.github.natswarchuan.common.util.CsvCellTypeCoercionUtil;
import io.github.natswarchuan.common.util.CsvParsingAndCoercionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.dto.BulkImportRowContextDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.util.CsvImportSecurityGuardUtil;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise bulk data ingestion helper orchestrating CSV parsing, header-to-field matching,
 * cached entity instantiation, and chunked database persistence.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class CsvDataImportHelper {

  /**
   * Imports records from CSV content using default chunk size.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param csvContent raw CSV content
   * @param deps bundled dependencies
   * @return {@link BatchExecutionResultDto}
   */
  public <E> BatchExecutionResultDto importCsv(
      final Class<E> entityClass,
      final String csvContent,
      final ProxyInvocationDependenciesHelper deps) {
    return importCsvWithChunkSize(
        BulkImportRowContextDto.<E>builder()
            .entityClass(entityClass).content(csvContent)
            .chunkSize(CommonConstant.DEFAULT_CHUNK_SIZE).deps(deps).build());
  }

  /**
   * Imports records from CSV content with specified chunk size.
   *
   * @param <E> entity type
   * @param req bulk import request descriptor
   * @return {@link BatchExecutionResultDto}
   */
  public <E> BatchExecutionResultDto importCsvWithChunkSize(final BulkImportRowContextDto<E> req) {
    final Class<E> entityClass = req.getEntityClass();
    final int chunkSize = req.getChunkSize();
    final ProxyInvocationDependenciesHelper deps = req.getDeps();
    Objects.requireNonNull(entityClass);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_IMPORT_CSV, entityClass.getSimpleName(), chunkSize);
    if (Objects.isNull(req.getContent())) {
      return buildEmptyBatchResult();
    }
    final List<String> lines = parseCsvLines(req.getContent());
    if (lines.isEmpty()) {
      return buildEmptyBatchResult();
    }
    CsvImportSecurityGuardUtil.validateImportRowLimit(lines.size() - CommonConstant.ONE);
    final List<Field> targetFields = resolveFieldsForHeaders(entityClass, parseCsvRowTokens(lines.get(CommonConstant.ZERO)));
    CsvImportSecurityGuardUtil.assertImportableTargetFields(entityClass, targetFields);
    final List<E> validEntities = new ArrayList<>();
    final List<BatchRowErrorDto> parseErrors = new ArrayList<>();
    for (int i = CommonConstant.ONE; i < lines.size(); i = i + CommonConstant.ONE) {
      processSingleDataRow(
          BulkImportRowContextDto.<E>builder()
              .entityClass(entityClass).dataLine(lines.get(i)).targetFields(targetFields)
              .index(i + CommonConstant.ONE).validEntities(validEntities).parseErrors(parseErrors).build());
    }
    BatchExecutionResultDto executionResult = null;
    if (!validEntities.isEmpty()) {
      CsvImportSecurityGuardUtil.injectSecurityScopesForImport(entityClass, deps, validEntities);
      executionResult = deps.getBatchProcessingService().executeChunkedBatch(entityClass, validEntities, chunkSize);
    }
    final BatchExecutionResultDto finalResult = mergeResults(lines.size() - CommonConstant.ONE, parseErrors, executionResult);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_IMPORT_CSV, entityClass.getSimpleName());
    return finalResult;
  }

  /**
   * Processes a single CSV data line and attempts entity population.
   *
   * @param <E> entity type
   * @param rowCtx single row processing descriptor
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> void processSingleDataRow(final BulkImportRowContextDto<E> rowCtx) {
    if (Objects.isNull(rowCtx.getDataLine())) {
      return;
    }
    final String trimmed = rowCtx.getDataLine().trim();
    if (trimmed.isEmpty()) {
      return;
    }
    final List<String> tokens = parseCsvRowTokens(trimmed);
    try {
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(rowCtx.getEntityClass());
      final E instance = (E) ctor.newInstance();
      final List<Field> targetFields = rowCtx.getTargetFields();
      for (int c = CommonConstant.ZERO; c < targetFields.size(); c = c + CommonConstant.ONE) {
        populateSingleField(
            BulkImportRowContextDto.<E>builder()
                .instance(instance).targetFields(targetFields).tokens(tokens).index(c).build());
      }
      rowCtx.getValidEntities().add(instance);
    } catch (final Exception ex) {
      rowCtx.getParseErrors().add(
          BatchRowErrorDto.builder()
              .rowIndex(rowCtx.getIndex()).fieldName(CommonConstant.FIELD_PAYLOAD)
              .errorCode(ErrorConstant.ERR_VALIDATION_FAILED).errorMessage(ex.getMessage()).build());
    }
  }

  /**
   * Populates a single attribute value on target entity instance.
   *
   * @param <E> entity type
   * @param cellCtx cell population context descriptor
   */
  public <E> void populateSingleField(final BulkImportRowContextDto<E> cellCtx) {
    final int colIndex = cellCtx.getIndex();
    if (colIndex >= cellCtx.getTokens().size()) {
      return;
    }
    final Field field = cellCtx.getTargetFields().get(colIndex);
    if (Objects.isNull(field)) {
      return;
    }
    final String rawCell = cellCtx.getTokens().get(colIndex);
    final Object convertedValue = convertValueToFieldType(rawCell, field.getType());
    setFieldValue(cellCtx.getInstance(), field, convertedValue);
  }

  /**
   * Merges parsing errors with database batch execution metrics.
   *
   * @param totalRows total data rows submitted
   * @param parseErrors parse-level errors
   * @param executionResult execution result
   * @return combined {@link BatchExecutionResultDto}
   */
  public BatchExecutionResultDto mergeResults(
      final int totalRows,
      final List<BatchRowErrorDto> parseErrors,
      final BatchExecutionResultDto executionResult) {
    final List<BatchRowErrorDto> combinedErrors = new ArrayList<>(parseErrors);
    int successCount = CommonConstant.ZERO;
    int processedCount = parseErrors.size();

    if (Objects.nonNull(executionResult)) {
      successCount = executionResult.getSuccessCount();
      processedCount = processedCount + executionResult.getTotalProcessed();
      combinedErrors.addAll(executionResult.getErrors());
    }

    return BatchExecutionResultDto.builder()
        .totalSubmitted(totalRows)
        .totalProcessed(processedCount)
        .successCount(successCount)
        .failureCount(combinedErrors.size())
        .errors(combinedErrors)
        .build();
  }

  /**
   * Builds an empty execution result when payload is blank.
   *
   * @return empty {@link BatchExecutionResultDto}
   */
  public BatchExecutionResultDto buildEmptyBatchResult() {
    return BatchExecutionResultDto.builder()
        .totalSubmitted(CommonConstant.ZERO)
        .totalProcessed(CommonConstant.ZERO)
        .successCount(CommonConstant.ZERO)
        .failureCount(CommonConstant.ZERO)
        .errors(new ArrayList<>())
        .build();
  }

  /** Splits raw CSV content into non-empty trimmed lines. */
  public List<String> parseCsvLines(final String csvContent) {
    return CsvParsingAndCoercionUtil.parseCsvLines(csvContent);
  }

  /** Parses a single CSV line into unescaped RFC-4180 cell tokens. */
  public List<String> parseCsvRowTokens(final String line) {
    return CsvParsingAndCoercionUtil.parseCsvRowTokens(line);
  }

  /**
   * Resolves field references on entity for each header token.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param headers list of header names
   * @return list of matching fields
   */
  public <E> List<Field> resolveFieldsForHeaders(
      final Class<E> entityClass, final List<String> headers) {
    final List<Field> fields = new ArrayList<>();
    for (final String header : headers) {
      final String normalized = CsvParsingAndCoercionUtil.normalizeHeaderName(header);
      fields.add(findMatchingField(entityClass, normalized));
    }
    return fields;
  }

  /**
   * Locates matching declared or inherited field on entity class.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param normalizedHeader cleaned header name
   * @return matched {@link Field} or {@code null}
   */
  public <E> Field findMatchingField(final Class<E> entityClass, final String normalizedHeader) {
    return CsvCellTypeCoercionUtil.findMatchingField(entityClass, normalizedHeader);
  }

  /** Converts cell string into target attribute type. */
  public Object convertValueToFieldType(final String cellValue, final Class<?> targetType) {
    return CsvCellTypeCoercionUtil.convertValueToFieldType(cellValue, targetType);
  }

  /**
   * Sets attribute value on entity instance using reflection.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param field target field
   * @param value converted value
   */
  public <E> void setFieldValue(final E entity, final Field field, final Object value) {
    final Exception failure = CsvCellTypeCoercionUtil.assignFieldValueSafely(entity, field, value);
    if (Objects.nonNull(failure)) {
      log.warn(CommonConstant.STR_FAILED_TO_SET_FIELD_VALUE_FOR_ATTRIB, field.getName(), failure);
    }
  }
}
