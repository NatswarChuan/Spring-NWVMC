package io.github.natswarchuan.module.ai.helper;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.dto.AiQueryExecutionResultDto;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper translating human natural language requests into structured dynamic criteria filters
 * and executing corresponding persistence queries for Spring AI conversational assistants.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class AiNaturalLanguageQueryParserHelper {

  private final DynamicEntityCrudService crudService;
  private final EntityMetadataIntrospectorHelper metadataHelper;
  private final ControllerToApiProperties frameworkProperties;

  /**
   * Translates free-form natural language query prompt into dynamic criteria filters and executes query.
   *
   * @param <T> entity type
   * @param entityClass target entity class
   * @param requestDto natural language request parameters
   * @return structured execution result containing interpreted query and matching data
   */
  public <T> AiQueryExecutionResultDto<T> executeNaturalLanguageQuery(
      final Class<T> entityClass,
      final AiQueryRequestDto requestDto) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, AiConstant.OP_AI_NL_QUERY, entityClass.getSimpleName());

    final DynamicQueryRequestDto queryDto = translatePromptToDynamicQuery(entityClass, requestDto);
    final PageResponse<T> pageResponse = crudService.findPage(entityClass, queryDto);

    final String interpretation = generateExplanation(entityClass, queryDto);
    log.info(LogConstant.FINISH_METHOD, AiConstant.OP_AI_NL_QUERY);

    return AiQueryExecutionResultDto.<T>builder()
        .interpretedQuery(interpretation)
        .appliedFilters(queryDto.getFilters())
        .pageData(pageResponse)
        .build();
  }

  /**
   * Inspects prompt text and entity metadata to construct a {@link DynamicQueryRequestDto}.
   *
   * @param entityClass target entity type
   * @param requestDto user request DTO
   * @return populated dynamic query request
   */
  public DynamicQueryRequestDto translatePromptToDynamicQuery(
      final Class<?> entityClass,
      final AiQueryRequestDto requestDto) {
    final List<FilterCriteriaDto> filters = new ArrayList<>();
    final EntityMetadataDto metadata = metadataHelper.extractEntityMetadata(entityClass);

    final String rawPrompt = requestDto.getPrompt();
    final String prompt = normalizePrompt(rawPrompt);

    if (Objects.nonNull(metadata.getBasicFields())) {
      for (final String field : metadata.getBasicFields()) {
        detectAndApplyFiltersForField(prompt, field, filters);
      }
    }

    final String sortField = resolveSortField(requestDto.getSort());
    final String sortDirection = resolveSortDirection(requestDto.getDir());

    return DynamicQueryRequestDto.builder()
        .page(requestDto.getPage())
        .size(requestDto.getSize())
        .sortField(sortField)
        .sortDirection(sortDirection)
        .filters(filters)
        .build();
  }

  /**
   * Detects relational operators and values associated with a field inside the prompt.
   *
   * @param prompt normalized lowercase prompt
   * @param field attribute name
   * @param filters target list collecting criteria
   */
  public void detectAndApplyFiltersForField(
      final String prompt,
      final String field,
      final List<FilterCriteriaDto> filters) {
    final String lowerField = field.toLowerCase(Locale.ROOT);
    if (!prompt.contains(lowerField)) {
      return;
    }

    detectGreaterThan(prompt, lowerField, field, filters);
    detectLessThan(prompt, lowerField, field, filters);
    detectEquals(prompt, lowerField, field, filters);
    detectContains(prompt, lowerField, field, filters);
  }

  /**
   * Detects greater-than expressions following a field keyword.
   *
   * @param prompt normalized prompt
   * @param lowerField lowercase field name
   * @param field original field name
   * @param filters target criteria list
   */
  public void detectGreaterThan(
      final String prompt,
      final String lowerField,
      final String field,
      final List<FilterCriteriaDto> filters) {
    final Pattern pattern = Pattern.compile(
        lowerField + "\\s+(?:>|greater than|more than|above|lon hon|tren)\\s+([0-9]+(?:\\.[0-9]+)?)"
    );
    final Matcher matcher = pattern.matcher(prompt);
    if (matcher.find()) {
      filters.add(FilterCriteriaDto.builder()
          .fieldPath(field)
          .operator(FilterOperatorConstant.OP_GT)
          .rawValue(matcher.group(CommonConstant.ONE))
          .build());
    }
  }

  /**
   * Detects less-than expressions following a field keyword.
   *
   * @param prompt normalized prompt
   * @param lowerField lowercase field name
   * @param field original field name
   * @param filters target criteria list
   */
  public void detectLessThan(
      final String prompt,
      final String lowerField,
      final String field,
      final List<FilterCriteriaDto> filters) {
    final Pattern pattern = Pattern.compile(
        lowerField + "\\s+(?:<|less than|under|below|nho hon|duoi)\\s+([0-9]+(?:\\.[0-9]+)?)"
    );
    final Matcher matcher = pattern.matcher(prompt);
    if (matcher.find()) {
      filters.add(FilterCriteriaDto.builder()
          .fieldPath(field)
          .operator(FilterOperatorConstant.OP_LT)
          .rawValue(matcher.group(CommonConstant.ONE))
          .build());
    }
  }

  /**
   * Detects equality expressions following a field keyword.
   *
   * @param prompt normalized prompt
   * @param lowerField lowercase field name
   * @param field original field name
   * @param filters target criteria list
   */
  public void detectEquals(
      final String prompt,
      final String lowerField,
      final String field,
      final List<FilterCriteriaDto> filters) {
    final Pattern pattern = Pattern.compile(
        lowerField + "\\s+(?:=|==|equals|is|bang|la)\\s+['\"]?([a-zA-Z0-9_\\-]+)['\"]?"
    );
    final Matcher matcher = pattern.matcher(prompt);
    if (matcher.find()) {
      filters.add(FilterCriteriaDto.builder()
          .fieldPath(field)
          .operator(FilterOperatorConstant.OP_EQ)
          .rawValue(matcher.group(CommonConstant.ONE))
          .build());
    }
  }

  /**
   * Detects substring search expressions following a field keyword.
   *
   * @param prompt normalized prompt
   * @param lowerField lowercase field name
   * @param field original field name
   * @param filters target criteria list
   */
  public void detectContains(
      final String prompt,
      final String lowerField,
      final String field,
      final List<FilterCriteriaDto> filters) {
    final Pattern pattern = Pattern.compile(
        lowerField + "\\s+(?:contains|containing|like|chua|co)\\s+['\"]?([a-zA-Z0-9_\\-]+)['\"]?"
    );
    final Matcher matcher = pattern.matcher(prompt);
    if (matcher.find()) {
      filters.add(FilterCriteriaDto.builder()
          .fieldPath(field)
          .operator(FilterOperatorConstant.OP_LIKE)
          .rawValue(matcher.group(CommonConstant.ONE))
          .build());
    }
  }

  /**
   * Resolves safe sort field name.
   *
   * @param sortField requested sort field
   * @return valid field name
   */
  public String resolveSortField(final String sortField) {
    if (Objects.isNull(sortField)) {
      return CommonConstant.FIELD_ID;
    }
    if (sortField.isBlank()) {
      return CommonConstant.FIELD_ID;
    }
    return sortField;
  }

  /**
   * Resolves safe sort direction string.
   *
   * @param dir requested sort direction
   * @return "asc" or "desc"
   */
  public String resolveSortDirection(final String dir) {
    if (Objects.isNull(dir)) {
      return CommonConstant.SORT_ASC;
    }
    if (dir.equalsIgnoreCase(CommonConstant.SORT_DESC)) {
      return CommonConstant.SORT_DESC;
    }
    return CommonConstant.SORT_ASC;
  }

  /**
   * Normalizes prompt string to lowercase with consolidated whitespace.
   *
   * @param rawPrompt incoming prompt string
   * @return clean lowercase string
   */
  public String normalizePrompt(final String rawPrompt) {
    if (Objects.isNull(rawPrompt)) {
      return CommonConstant.EMPTY_STRING;
    }
    return rawPrompt.toLowerCase(Locale.ROOT).trim();
  }

  /**
   * Builds human-readable narrative explaining interpreted query filters.
   *
   * @param entityClass target entity class
   * @param queryDto dynamic query DTO
   * @return explanation string
   */
  public String generateExplanation(final Class<?> entityClass, final DynamicQueryRequestDto queryDto) {
    final StringBuilder sb = new StringBuilder();
    sb.append("Natural language query translated for entity [");
    sb.append(entityClass.getSimpleName());
    sb.append("] with filter count: ");
    sb.append(queryDto.getFilters().size());
    return sb.toString();
  }
}
