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
    return importCsvWithChunkSize(entityClass, csvContent, CommonConstant.DEFAULT_CHUNK_SIZE, deps);
  }

  /**
   * Imports records from CSV content with specified chunk size.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param csvContent raw CSV content
   * @param chunkSize chunk size for persistence
   * @param deps bundled dependencies
   * @return {@link BatchExecutionResultDto}
   */
  public <E> BatchExecutionResultDto importCsvWithChunkSize(
      final Class<E> entityClass,
      final String csvContent,
      final int chunkSize,
      final ProxyInvocationDependenciesHelper deps) {
    Objects.requireNonNull(entityClass);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_IMPORT_CSV,
        entityClass.getSimpleName(),
        chunkSize);

    if (Objects.isNull(csvContent)) {
      return buildEmptyBatchResult();
    }
    final List<String> lines = parseCsvLines(csvContent);
    if (lines.isEmpty()) {
      return buildEmptyBatchResult();
    }
    CsvImportSecurityGuardUtil.validateImportRowLimit(lines.size() - CommonConstant.ONE);

    final List<String> headerTokens = parseCsvRowTokens(lines.get(CommonConstant.ZERO));
    final List<Field> targetFields = resolveFieldsForHeaders(entityClass, headerTokens);
    CsvImportSecurityGuardUtil.assertImportableTargetFields(entityClass, targetFields);
    final List<E> validEntities = new ArrayList<>();
    final List<BatchRowErrorDto> parseErrors = new ArrayList<>();

    for (int i = CommonConstant.ONE; i < lines.size(); i = i + CommonConstant.ONE) {
      processSingleDataRow(
          entityClass, lines.get(i), targetFields, i + CommonConstant.ONE, validEntities, parseErrors);
    }

    BatchExecutionResultDto executionResult = null;
    if (!validEntities.isEmpty()) {
      ControllerProxyContextUtil.injectTenantIdForListIfPresent(deps, validEntities);
      CsvImportSecurityGuardUtil.injectOwnerFieldForListIfActive(entityClass, deps, validEntities);
      executionResult =
          deps.getBatchProcessingService().executeChunkedBatch(entityClass, validEntities, chunkSize);
    }

    final BatchExecutionResultDto finalResult =
        mergeResults(lines.size() - CommonConstant.ONE, parseErrors, executionResult);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_IMPORT_CSV,
        entityClass.getSimpleName());
    return finalResult;
  }

  /**
   * Processes a single CSV data line and attempts entity population.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param dataLine data line text
   * @param targetFields resolved fields
   * @param rowNumber CSV line index
   * @param validEntities accumulation list for valid records
   * @param parseErrors accumulation list for parsing errors
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> void processSingleDataRow(
      final Class<E> entityClass,
      final String dataLine,
      final List<Field> targetFields,
      final int rowNumber,
      final List<E> validEntities,
      final List<BatchRowErrorDto> parseErrors) {
    if (Objects.isNull(dataLine)) {
      return;
    }
    final String trimmed = dataLine.trim();
    if (trimmed.isEmpty()) {
      return;
    }
    final List<String> tokens = parseCsvRowTokens(trimmed);
    try {
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(entityClass);
      final E instance = (E) ctor.newInstance();
      for (int c = CommonConstant.ZERO; c < targetFields.size(); c = c + CommonConstant.ONE) {
        populateSingleField(instance, targetFields, tokens, c);
      }
      validEntities.add(instance);
    } catch (final Exception ex) {
      final BatchRowErrorDto rowError =
          BatchRowErrorDto.builder()
              .rowIndex(rowNumber)
              .fieldName(CommonConstant.FIELD_PAYLOAD)
              .errorCode(ErrorConstant.ERR_VALIDATION_FAILED)
              .errorMessage(ex.getMessage())
              .build();
      parseErrors.add(rowError);
    }
  }

  /**
   * Populates a single attribute value on target entity instance.
   *
   * @param <E> entity type
   * @param instance entity instance
   * @param targetFields fields
   * @param tokens parsed cell tokens
   * @param colIndex column index
   */
  public <E> void populateSingleField(
      final E instance,
      final List<Field> targetFields,
      final List<String> tokens,
      final int colIndex) {
    if (colIndex >= tokens.size()) {
      return;
    }
    final Field field = targetFields.get(colIndex);
    if (Objects.isNull(field)) {
      return;
    }
    final String rawCell = tokens.get(colIndex);
    final Object convertedValue = convertValueToFieldType(rawCell, field.getType());
    setFieldValue(instance, field, convertedValue);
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
