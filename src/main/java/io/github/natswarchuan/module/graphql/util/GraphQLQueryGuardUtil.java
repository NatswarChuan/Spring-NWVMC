package io.github.natswarchuan.module.graphql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import java.util.Objects;

/**
 * Pure stateless GraphQL query-depth, complexity, and schema-introspection security guard.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class GraphQLQueryGuardUtil {

  private GraphQLQueryGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Verifies that GraphQL introspection ({@code /schema}, {@code __schema}, {@code __type}) is
   * enabled under current {@link SecurityPolicyProperties}.
   *
   * @param properties framework configuration properties (nullable in standalone unit tests)
   */
  public static void assertIntrospectionAllowed(final ControllerToApiProperties properties) {
    if (isIntrospectionEnabled(properties)) {
      return;
    }
    throw new AccessDeniedBusinessException(
        GraphQLConstant.QUERY_INTROSPECTION_SCHEMA, SecurityConstant.MSG_FORBIDDEN);
  }

  /** Returns whether GraphQL schema introspection is currently permitted. */
  public static boolean isIntrospectionEnabled(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return false;
    }
    final SecurityPolicyProperties security = properties.getSecurity();
    if (Objects.isNull(security)) {
      return false;
    }
    return security.isGraphqlIntrospectionEnabled();
  }

  /** Rejects GraphQL mutations with HTTP 403 unless {@code graphqlMutationsEnabled = true}. */
  public static void assertMutationsAllowed(final ControllerToApiProperties properties) {
    if (isMutationsEnabled(properties)) {
      return;
    }
    throw new AccessDeniedBusinessException(
        GraphQLConstant.ERR_MUTATIONS_DISABLED, SecurityConstant.MSG_FORBIDDEN);
  }

  /** Returns whether GraphQL mutation operations are explicitly opted in. */
  public static boolean isMutationsEnabled(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return false;
    }
    final SecurityPolicyProperties security = properties.getSecurity();
    if (Objects.isNull(security)) {
      return false;
    }
    return security.isGraphqlMutationsEnabled();
  }

  /**
   * Rejects GraphQL documents exceeding configured nesting depth or token complexity ceilings.
   *
   * @param query raw GraphQL query string
   * @param properties bound framework properties
   */
  public static void assertQueryWithinLimits(
      final String query, final ControllerToApiProperties properties) {
    if (Objects.isNull(query)) {
      return;
    }
    final int maxDepth = resolveMaxDepth(properties);
    final int maxComplexity = resolveMaxComplexity(properties);
    final int observedDepth = measureMaxBraceDepth(query);
    if (observedDepth > maxDepth) {
      throw new InvalidParameterException(
          GraphQLConstant.KEYWORD_QUERY, ErrorConstant.MSG_INVALID_PARAMETER);
    }
    final int observedTokens = estimateFieldComplexity(query);
    if (observedTokens > maxComplexity) {
      throw new InvalidParameterException(
          GraphQLConstant.KEYWORD_QUERY, ErrorConstant.MSG_INVALID_PARAMETER);
    }
    assertAliasBudgetWithinLimit(query, maxDepth);
  }

  /** Rejects queries packing excessive aliased root selections (alias amplification guard). */
  public static void assertAliasBudgetWithinLimit(final String query, final int maxDepth) {
    final int maxAliases = Math.max(CommonConstant.TWO, maxDepth * CommonConstant.TWO);
    int aliasCount = CommonConstant.ZERO;
    for (int i = CommonConstant.ZERO; i < query.length(); i++) {
      if (query.charAt(i) == ':') {
        aliasCount = aliasCount + CommonConstant.ONE;
      }
    }
    if (aliasCount > maxAliases * CommonConstant.FIVE) {
      throw new InvalidParameterException(
          GraphQLConstant.KEYWORD_QUERY, ErrorConstant.MSG_INVALID_PARAMETER);
    }
  }

  /** Resolves effective positive maximum GraphQL nesting depth. */
  public static int resolveMaxDepth(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return SecurityConstant.DEFAULT_GRAPHQL_MAX_DEPTH;
    }
    final SecurityPolicyProperties security = properties.getSecurity();
    if (Objects.isNull(security)) {
      return SecurityConstant.DEFAULT_GRAPHQL_MAX_DEPTH;
    }
    if (security.getGraphqlMaxQueryDepth() <= CommonConstant.ZERO) {
      return SecurityConstant.DEFAULT_GRAPHQL_MAX_DEPTH;
    }
    return security.getGraphqlMaxQueryDepth();
  }

  /** Resolves effective positive maximum GraphQL field/operation complexity count. */
  public static int resolveMaxComplexity(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return SecurityConstant.DEFAULT_GRAPHQL_MAX_COMPLEXITY;
    }
    final SecurityPolicyProperties security = properties.getSecurity();
    if (Objects.isNull(security)) {
      return SecurityConstant.DEFAULT_GRAPHQL_MAX_COMPLEXITY;
    }
    if (security.getGraphqlMaxQueryComplexity() <= CommonConstant.ZERO) {
      return SecurityConstant.DEFAULT_GRAPHQL_MAX_COMPLEXITY;
    }
    return security.getGraphqlMaxQueryComplexity();
  }

  /** Counts maximum unquoted curly-brace nesting depth across a GraphQL document. */
  public static int measureMaxBraceDepth(final String query) {
    int depth = CommonConstant.ZERO;
    int maxDepth = CommonConstant.ZERO;
    boolean inQuotes = false;
    for (int i = CommonConstant.ZERO; i < query.length(); i++) {
      final char ch = query.charAt(i);
      if (ch == '"') {
        inQuotes = toggleQuoteIfUnescaped(query, i, inQuotes);
        continue;
      }
      if (inQuotes) {
        continue;
      }
      depth = updateDepthCounter(depth, ch);
      if (depth > maxDepth) {
        maxDepth = depth;
      }
    }
    return maxDepth;
  }

  /** Updates running brace depth ignoring non-brace characters. */
  public static int updateDepthCounter(final int depth, final char ch) {
    if (ch == GraphQLConstant.CHAR_OPEN_BRACE) {
      return depth + CommonConstant.ONE;
    }
    if (ch == GraphQLConstant.CHAR_CLOSE_BRACE) {
      return Math.max(CommonConstant.ZERO, depth - CommonConstant.ONE);
    }
    return depth;
  }

  /** Toggles string-literal quote flag unless escaped by an odd run of preceding backslashes. */
  public static boolean toggleQuoteIfUnescaped(
      final String query, final int index, final boolean currentQuoteState) {
    int backslashes = CommonConstant.ZERO;
    int cursor = index - CommonConstant.ONE;
    while (cursor >= CommonConstant.ZERO) {
      if (query.charAt(cursor) != CommonConstant.CHAR_BACKSLASH) {
        break;
      }
      backslashes = backslashes + CommonConstant.ONE;
      cursor = cursor - CommonConstant.ONE;
    }
    if ((backslashes % CommonConstant.TWO) == CommonConstant.ONE) {
      return currentQuoteState;
    }
    return !currentQuoteState;
  }

  /** Counts approximate field selection complexity tokens in a GraphQL query. */
  public static int estimateFieldComplexity(final String query) {
    final String[] tokens = query.trim().split(GraphQLConstant.REGEX_SPLIT_FIELDS);
    return tokens.length;
  }
}
