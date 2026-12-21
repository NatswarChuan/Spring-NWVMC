package io.github.natswarchuan.module.ai.util;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure Java stateless utility enforcing AI prompt length guardrails, bounded page-size limits,
 * and bounded compiled regex pattern caching for natural language query parsing.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class AiRegexPatternCacheUtil {

  private AiRegexPatternCacheUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Rejects natural language query prompts exceeding {@link AiConstant#MAX_PROMPT_LENGTH}.
   *
   * @param rawPrompt candidate user prompt text
   */
  public static void validatePromptLength(final String rawPrompt) {
    if (Objects.isNull(rawPrompt)) {
      return;
    }
    if (rawPrompt.length() > AiConstant.MAX_PROMPT_LENGTH) {
      throw new InvalidParameterException(AiConstant.METHOD_AI_QUERY, AiConstant.MSG_PROMPT_TOO_LONG);
    }
  }

  /**
   * Resolves a compiled {@link Pattern} from the bounded AI pattern cache, compiling cleanly on
   * first miss.
   *
   * @param regexPattern full regular expression string
   * @return cached compiled {@link Pattern}
   */
  public static Pattern resolveOrCompilePattern(final String regexPattern) {
    return AiConstant.AI_PATTERN_CACHE.get(regexPattern, Pattern::compile);
  }

  /**
   * Clamps requested zero-based page index against {@link CommonConstant#DEFAULT_PAGE_NUMBER}.
   *
   * @param requestedPage incoming page index
   * @return non-negative page number
   */
  public static int normalizePageNumber(final int requestedPage) {
    if (requestedPage < CommonConstant.ZERO) {
      return CommonConstant.DEFAULT_PAGE_NUMBER;
    }
    return requestedPage;
  }

  /**
   * Clamps requested page size against configured framework defaults and upper bounds.
   *
   * @param requestedSize incoming page size
   * @param frameworkProperties bound framework properties (nullable)
   * @return safe positive page size
   */
  public static int normalizePageSize(
      final int requestedSize, final ControllerToApiProperties frameworkProperties) {
    int defaultSize = CommonConstant.DEFAULT_PAGE_SIZE;
    int maxSize = CommonConstant.MAX_PAGE_SIZE;
    if (Objects.nonNull(frameworkProperties)) {
      if (frameworkProperties.getDefaultPageSize() > CommonConstant.ZERO) {
        defaultSize = frameworkProperties.getDefaultPageSize();
      }
      if (frameworkProperties.getMaxPageSize() > CommonConstant.ZERO) {
        maxSize = frameworkProperties.getMaxPageSize();
      }
    }
    if (requestedSize <= CommonConstant.ZERO) {
      return defaultSize;
    }
    if (requestedSize > maxSize) {
      return maxSize;
    }
    return requestedSize;
  }

  /**
   * Detects comparison or substring expressions for {@code lowerField} using cached patterns.
   *
   * @param prompt normalized lowercase prompt
   * @param lowerField lowercase field name
   * @param field original field name
   * @param filters collected filter criteria list
   */
  public static void detectFieldOperators(
      final String prompt,
      final String lowerField,
      final String field,
      final List<FilterCriteriaDto> filters) {
    final String boundedField =
        AiConstant.REGEX_WORD_BOUNDARY
            + Pattern.quote(lowerField)
            + AiConstant.REGEX_WORD_BOUNDARY;
    detectSingleOperator(
        prompt,
        boundedField + CommonConstant.STR_S_GREATER_THAN_MORE_THAN_ABOVE_LON_H,
        field,
        FilterOperatorConstant.OP_GT,
        filters);
    detectSingleOperator(
        prompt,
        boundedField + CommonConstant.STR_S_LESS_THAN_UNDER_BELOW_NHO_HON_DUOI,
        field,
        FilterOperatorConstant.OP_LT,
        filters);
    detectSingleOperator(
        prompt,
        boundedField + CommonConstant.STR_S_EQUALS_IS_BANG_LA_S_A_Z_A_Z0_9,
        field,
        FilterOperatorConstant.OP_EQ,
        filters);
    detectSingleOperator(
        prompt,
        boundedField + CommonConstant.STR_S_CONTAINS_CONTAINING_LIKE_CHUA_CO_S,
        field,
        FilterOperatorConstant.OP_LIKE,
        filters);
  }

  /** Returns {@code true} when {@code lowerField} appears as a standalone word inside {@code prompt}. */
  public static boolean containsWholeFieldToken(final String prompt, final String lowerField) {
    final String boundedRegex =
        AiConstant.REGEX_WORD_BOUNDARY
            + Pattern.quote(lowerField)
            + AiConstant.REGEX_WORD_BOUNDARY;
    return resolveOrCompilePattern(boundedRegex).matcher(prompt).find();
  }

  /**
   * Matches a single regex pattern from cache and appends a criterion when matched.
   *
   * @param prompt normalized prompt
   * @param fullRegex compiled regex key
   * @param field original entity field name
   * @param operator filter operator constant
   * @param filters destination criteria list
   */
  public static void detectSingleOperator(
      final String prompt,
      final String fullRegex,
      final String field,
      final String operator,
      final List<FilterCriteriaDto> filters) {
    final Matcher matcher = resolveOrCompilePattern(fullRegex).matcher(prompt);
    if (matcher.find()) {
      filters.add(
          FilterCriteriaDto.builder()
              .fieldPath(field)
              .operator(operator)
              .rawValue(matcher.group(CommonConstant.ONE))
              .build());
    }
  }
}
