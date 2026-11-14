package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.ProxyInvocationDependenciesHelper;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Enterprise bulk data ingestion helper providing high-performance RFC-4180 CSV parsing,
 * column-to-field matching, type coercion, and chunked database persistence.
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
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_IMPORT_CSV, entityClass.getSimpleName(), chunkSize);

    if (Objects.isNull(csvContent)) {
      return buildEmptyBatchResult();
    }
    final List<String> lines = parseCsvLines(csvContent);
    if (lines.isEmpty()) {
      return buildEmptyBatchResult();
    }

    final String headerLine = lines.get(CommonConstant.ZERO);
    final List<String> headerTokens = parseCsvRowTokens(headerLine);
    final List<Field> targetFields = resolveFieldsForHeaders(entityClass, headerTokens);

    final List<E> validEntities = new ArrayList<>();
    final List<BatchRowErrorDto> parseErrors = new ArrayList<>();

    for (int i = CommonConstant.ONE; i < lines.size(); i = i + CommonConstant.ONE) {
      final String dataLine = lines.get(i);
      final int rowNumber = i + CommonConstant.ONE;
      processSingleDataRow(entityClass, dataLine, targetFields, rowNumber, validEntities, parseErrors);
    }

    BatchExecutionResultDto executionResult = null;
    if (!validEntities.isEmpty()) {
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
   * @param entityClass target entity class
   * @param dataLine data line text
   * @param targetFields resolved fields
   * @param rowNumber CSV line index
   * @param validEntities accumulation list for valid records
   * @param parseErrors accumulation list for parsing errors
   */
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
      final E instance = entityClass.getDeclaredConstructor().newInstance();
      for (int c = CommonConstant.ZERO; c < targetFields.size(); c = c + CommonConstant.ONE) {
        populateSingleField(instance, targetFields, tokens, c);
      }
      validEntities.add(instance);
    } catch (Exception ex) {
      final BatchRowErrorDto rowError = BatchRowErrorDto.builder()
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

  /**
   * Splits raw CSV content into individual lines.
   *
   * @param csvContent raw CSV content
   * @return list of lines
   */
  public List<String> parseCsvLines(final String csvContent) {
    final List<String> lines = new ArrayList<>();
    if (Objects.isNull(csvContent)) {
      return lines;
    }
    final String[] rawSplits = csvContent.split(EnterpriseOperationConstant.CSV_NEWLINE);
    for (final String line : rawSplits) {
      final String trimmed = line.replace("\r", CommonConstant.EMPTY_STRING).trim();
      if (!trimmed.isEmpty()) {
        lines.add(trimmed);
      }
    }
    return lines;
  }

  /**
   * Parses a single CSV line into cell tokens adhering to RFC-4180 quote escaping rules.
   *
   * @param line CSV line
   * @return list of unescaped cell tokens
   */
  public List<String> parseCsvRowTokens(final String line) {
    final List<String> tokens = new ArrayList<>();
    if (Objects.isNull(line)) {
      return tokens;
    }

    final StringBuilder cellBuilder = new StringBuilder();
    boolean inQuotes = false;

    for (int i = CommonConstant.ZERO; i < line.length(); i = i + CommonConstant.ONE) {
      final char ch = line.charAt(i);
      final boolean isQuote = (ch == '"');
      if (isQuote) {
        final int updatedIndex = processQuoteCharacter(line, i, cellBuilder, inQuotes);
        inQuotes = resolveNewQuoteState(inQuotes, updatedIndex, i);
        i = updatedIndex;
        continue;
      }
      final boolean splitComma = shouldSplitAtComma(ch, inQuotes);
      if (splitComma) {
        tokens.add(unescapeCell(cellBuilder.toString()));
        cellBuilder.setLength(CommonConstant.ZERO);
        continue;
      }
      cellBuilder.append(ch);
    }
    tokens.add(unescapeCell(cellBuilder.toString()));
    return tokens;
  }

  /**
   * Determines whether character is an unquoted cell delimiter.
   *
   * @param ch character
   * @param inQuotes current quote state
   * @return {@code true} if delimiter
   */
  public boolean shouldSplitAtComma(final char ch, final boolean inQuotes) {
    if (ch != ',') {
      return false;
    }
    return !inQuotes;
  }

  /**
   * Checks whether next character is an escaped quote RFC-4180.
   *
   * @param line raw line
   * @param currentIndex index
   * @return {@code true} if escaped
   */
  public boolean isEscapedQuote(final String line, final int currentIndex) {
    final int nextIdx = currentIndex + CommonConstant.ONE;
    if (nextIdx >= line.length()) {
      return false;
    }
    return line.charAt(nextIdx) == '"';
  }

  /**
   * Processes quote character and appends escaped quote if applicable.
   *
   * @param line line text
   * @param index current index
   * @param cellBuilder destination buffer
   * @param inQuotes current quote state
   * @return updated loop index
   */
  public int processQuoteCharacter(
      final String line,
      final int index,
      final StringBuilder cellBuilder,
      final boolean inQuotes) {
    if (!inQuotes) {
      return index;
    }
    final boolean escaped = isEscapedQuote(line, index);
    if (escaped) {
      cellBuilder.append('"');
      return index + CommonConstant.ONE;
    }
    return index;
  }

  /**
   * Resolves new inQuotes state after quote processing.
   *
   * @param currentInQuotes current state
   * @param updatedIndex new index
   * @param originalIndex starting index
   * @return new inQuotes state
   */
  public boolean resolveNewQuoteState(
      final boolean currentInQuotes,
      final int updatedIndex,
      final int originalIndex) {
    if (updatedIndex > originalIndex) {
      return currentInQuotes;
    }
    return !currentInQuotes;
  }

  /**
   * Strips outer quotes and unescapes internal double quotes.
   *
   * @param rawToken raw cell text
   * @return unescaped cell value
   */
  public String unescapeCell(final String rawToken) {
    if (Objects.isNull(rawToken)) {
      return CommonConstant.EMPTY_STRING;
    }
    String result = rawToken.trim();
    if (result.startsWith(EnterpriseOperationConstant.CSV_QUOTE)) {
      result = result.substring(CommonConstant.ONE);
    }
    if (result.endsWith(EnterpriseOperationConstant.CSV_QUOTE)) {
      result = result.substring(CommonConstant.ZERO, result.length() - CommonConstant.ONE);
    }
    return result.replace(
        EnterpriseOperationConstant.CSV_ESCAPED_QUOTE,
        EnterpriseOperationConstant.CSV_QUOTE
    ).trim();
  }

  /**
   * Resolves field references on entity for each header token.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param headers list of header names
   * @return list of matching fields
   */
  public <E> List<Field> resolveFieldsForHeaders(final Class<E> entityClass, final List<String> headers) {
    final List<Field> fields = new ArrayList<>();
    for (final String header : headers) {
      final String normalized = normalizeHeaderName(header);
      final Field field = findMatchingField(entityClass, normalized);
      fields.add(field);
    }
    return fields;
  }

  /**
   * Normalizes header name by stripping BOM characters and quotes.
   *
   * @param rawHeader raw column header
   * @return cleaned header name
   */
  public String normalizeHeaderName(final String rawHeader) {
    if (Objects.isNull(rawHeader)) {
      return CommonConstant.EMPTY_STRING;
    }
    return rawHeader.replace("\uFEFF", CommonConstant.EMPTY_STRING)
        .replace(EnterpriseOperationConstant.CSV_QUOTE, CommonConstant.EMPTY_STRING)
        .trim();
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
    if (normalizedHeader.isEmpty()) {
      return null;
    }
    final String camelCaseCandidate = toCamelCaseFromSnakeCase(normalizedHeader);

    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (isEligibleField(field, normalizedHeader, camelCaseCandidate)) {
        return field;
      }
    }
    return null;
  }

  /**
   * Checks whether field matches column candidate.
   *
   * @param field reflection field
   * @param rawCandidate normalized raw candidate
   * @param camelCandidate camelCase converted candidate
   * @return {@code true} if matching
   */
  public boolean isEligibleField(final Field field, final String rawCandidate, final String camelCandidate) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    final String name = field.getName();
    if (Objects.equals(name, rawCandidate)) {
      return true;
    }
    if (name.equalsIgnoreCase(rawCandidate)) {
      return true;
    }
    return name.equalsIgnoreCase(camelCandidate);
  }

  /**
   * Converts snake_case text to camelCase.
   *
   * @param snakeCase snake_case string
   * @return camelCase string
   */
  public String toCamelCaseFromSnakeCase(final String snakeCase) {
    if (Objects.isNull(snakeCase)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String[] parts = snakeCase.split(EnterpriseOperationConstant.UNDERSCORE_SEPARATOR);
    if (parts.length <= CommonConstant.ONE) {
      return snakeCase;
    }

    final StringBuilder sb = new StringBuilder(parts[CommonConstant.ZERO].toLowerCase(Locale.ROOT));
    for (int i = CommonConstant.ONE; i < parts.length; i = i + CommonConstant.ONE) {
      final String part = parts[i];
      if (!part.isEmpty()) {
        sb.append(Character.toUpperCase(part.charAt(CommonConstant.ZERO)));
        if (part.length() > CommonConstant.ONE) {
          sb.append(part.substring(CommonConstant.ONE).toLowerCase(Locale.ROOT));
        }
      }
    }
    return sb.toString();
  }

  /**
   * Converts cell string into target attribute type.
   *
   * @param cellValue raw cell value
   * @param targetType destination type
   * @return coerced value
   */
  public Object convertValueToFieldType(final String cellValue, final Class<?> targetType) {
    if (Objects.isNull(cellValue)) {
      return null;
    }
    final String trimmed = cellValue.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    if (Objects.equals(targetType, String.class)) {
      return trimmed;
    }
    if (Objects.equals(targetType, UUID.class)) {
      return UUID.fromString(trimmed);
    }
    if (Objects.equals(targetType, BigDecimal.class)) {
      return new BigDecimal(trimmed);
    }
    if (Objects.equals(targetType, Integer.class)) {
      return Integer.valueOf(trimmed);
    }
    if (Objects.equals(targetType, int.class)) {
      return Integer.valueOf(trimmed);
    }
    if (Objects.equals(targetType, Long.class)) {
      return Long.valueOf(trimmed);
    }
    if (Objects.equals(targetType, long.class)) {
      return Long.valueOf(trimmed);
    }
    if (Objects.equals(targetType, Double.class)) {
      return Double.valueOf(trimmed);
    }
    if (Objects.equals(targetType, double.class)) {
      return Double.valueOf(trimmed);
    }
    if (Objects.equals(targetType, Boolean.class)) {
      return Boolean.valueOf(trimmed);
    }
    if (Objects.equals(targetType, boolean.class)) {
      return Boolean.valueOf(trimmed);
    }
    if (Objects.equals(targetType, LocalDate.class)) {
      return LocalDate.parse(trimmed);
    }
    if (Objects.equals(targetType, Instant.class)) {
      return Instant.parse(trimmed);
    }
    if (Objects.equals(targetType, LocalDateTime.class)) {
      return LocalDateTime.parse(trimmed);
    }
    return trimmed;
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
    try {
      field.setAccessible(true);
      field.set(entity, value);
    } catch (Exception ex) {
      log.warn("Failed to set field value for attribute: {}", field.getName(), ex);
    }
  }
}

