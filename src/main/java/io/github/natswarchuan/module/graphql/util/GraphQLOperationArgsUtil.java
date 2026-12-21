package io.github.natswarchuan.module.graphql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;

/**
 * Pure stateless utility translating GraphQL argument strings into bounded query DTOs, entity
 * names, and UUID identifiers.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class GraphQLOperationArgsUtil {

  private GraphQLOperationArgsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Builds a bounded {@link DynamicQueryRequestDto} from GraphQL list/count arguments. */
  public static DynamicQueryRequestDto buildListQueryFromArgs(final String argsString) {
    final int page =
        Math.max(
            CommonConstant.ZERO,
            GraphQLQueryParserUtil.extractIntArg(
                argsString, GraphQLConstant.ARG_PAGE, CommonConstant.DEFAULT_PAGE_NUMBER));
    final int requestedSize =
        GraphQLQueryParserUtil.extractIntArg(
            argsString, GraphQLConstant.ARG_SIZE, CommonConstant.MAX_PAGE_SIZE);
    final int size =
        Math.max(CommonConstant.ONE, Math.min(requestedSize, CommonConstant.MAX_PAGE_SIZE));
    final String rawSort =
        GraphQLQueryParserUtil.extractStringArg(argsString, GraphQLConstant.ARG_SORT);
    final String sort = resolveDefaultedArg(rawSort, CommonConstant.FIELD_ID);
    final String rawDir =
        GraphQLQueryParserUtil.extractStringArg(argsString, GraphQLConstant.ARG_DIR);
    final String dir = resolveDefaultedArg(rawDir, CommonConstant.SORT_ASC);
    final String filter =
        GraphQLQueryParserUtil.extractStringArg(argsString, GraphQLConstant.ARG_FILTER);
    final List<FilterCriteriaDto> filters = new ArrayList<>();
    if (Objects.nonNull(filter)) {
      if (!filter.isBlank()) {
        return DynamicQueryRequestDto.builder()
            .page(page)
            .size(size)
            .sortField(sort)
            .sortDirection(dir)
            .searchKeyword(filter)
            .filters(filters)
            .build();
      }
    }
    return DynamicQueryRequestDto.builder()
        .page(page)
        .size(size)
        .sortField(sort)
        .sortDirection(dir)
        .filters(filters)
        .build();
  }

  /** Returns {@code candidate} when non-null and non-blank, otherwise {@code fallback}. */
  public static String resolveDefaultedArg(final String candidate, final String fallback) {
    if (Objects.isNull(candidate)) {
      return fallback;
    }
    if (candidate.isBlank()) {
      return fallback;
    }
    return candidate;
  }

  /** Extracts normalized singular entity name from prefixed plural GraphQL operation name. */
  public static String resolvePluralEntityName(final String opName, final String prefix) {
    final String raw = opName.substring(prefix.length());
    if (raw.endsWith(CommonConstant.PLURAL_S_SUFFIX)) {
      return raw.substring(CommonConstant.ZERO, raw.length() - CommonConstant.ONE);
    }
    return raw;
  }

  /** Extracts target UUID from GraphQL arguments string. */
  public static UUID extractIdArgument(final String argsString) {
    if (Objects.isNull(argsString)) {
      return null;
    }
    final Matcher matcher = GraphQLConstant.ARG_ID_PATTERN.matcher(argsString);
    if (matcher.find()) {
      return UUID.fromString(matcher.group(CommonConstant.ONE));
    }
    return null;
  }
}
