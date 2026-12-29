package io.github.natswarchuan.module.schema.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import io.github.natswarchuan.module.schema.constant.TanStackCodegenConstant;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless code generator emitting typed {@code @tanstack/react-query} v5 hooks backed by
 * an inline error-checking {@code requestJson} helper, {@code RequestOptions} headers/abort
 * forwarding, {@code encodeURIComponent(id)}, and sibling {@code ./typescript} type imports.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public final class TanStackQueryCodegenUtil {

  private TanStackQueryCodegenUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Generates a TypeScript module exporting typed TanStack Query v5 hooks for {@code entityClass}. */
  public static String generateTanStackHooks(final Class<?> entityClass) {
    return generateTanStackHooks(entityClass, null);
  }

  /** Generates TanStack Query v5 hooks targeting an explicit or derived REST base path. */
  public static String generateTanStackHooks(
      final Class<?> entityClass, final String customBasePath) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String entity = entityClass.getSimpleName();
    final String key = entity.toLowerCase(Locale.ROOT);
    final String pathConst = toIdentifierPrefix(entity) + TanStackCodegenConstant.TS_BASE_PATH_SUFFIX;
    final String basePath = escapeSingleQuotedPath(resolvePath(entityClass, customBasePath));
    final StringBuilder sb = new StringBuilder();
    appendPreambleAndImports(sb, entity, pathConst, basePath);
    appendQueryHooks(sb, entity, key, pathConst);
    appendMutationHooks(sb, entity, key, pathConst);
    return sb.toString();
  }

  /** Resolves explicit or default entity REST path without trailing slashes. */
  public static String resolvePath(final Class<?> entityClass, final String customBasePath) {
    String raw = NamingConventionUtil.buildRestEndpointPath(entityClass.getSimpleName());
    if (Objects.nonNull(customBasePath)) {
      if (!customBasePath.isBlank()) {
        raw = customBasePath.trim();
      }
    }
    while (raw.endsWith(CommonConstant.SLASH_SEPARATOR)) {
      if (raw.length() <= CommonConstant.ONE) {
        break;
      }
      raw = raw.substring(CommonConstant.ZERO, raw.length() - CommonConstant.ONE);
    }
    return raw;
  }

  /** Escapes single quotes and backslashes for safe TypeScript string literal embedding. */
  public static String escapeSingleQuotedPath(final String path) {
    if (Objects.isNull(path)) {
      return TanStackCodegenConstant.TS_DEFAULT_BASE_PATH;
    }
    return path.replace(
            TanStackCodegenConstant.LITERAL_BACKSLASH, TanStackCodegenConstant.ESCAPED_BACKSLASH)
        .replace(
            TanStackCodegenConstant.LITERAL_SINGLE_QUOTE,
            TanStackCodegenConstant.ESCAPED_SINGLE_QUOTE);
  }

  /** Converts arbitrary entity names into uppercase TypeScript identifier prefixes. */
  public static String toIdentifierPrefix(final String entity) {
    return entity
        .replaceAll(TanStackCodegenConstant.REGEX_NON_IDENTIFIER, CommonConstant.UNDERSCORE_SEPARATOR)
        .toUpperCase(Locale.ROOT);
  }

  /** Appends TanStack Query imports, sibling {@code ./typescript} type import, and {@code requestJson}. */
  public static void appendPreambleAndImports(
      final StringBuilder sb, final String entity, final String pathConst, final String basePath) {
    sb.append(TanStackCodegenConstant.TS_IMPORT_TANSTACK)
        .append(TanStackCodegenConstant.TS_IMPORT_TYPE_PREFIX)
        .append(entity)
        .append(TanStackCodegenConstant.TS_IMPORT_TYPE_SUFFIX)
        .append(TanStackCodegenConstant.TS_REQUEST_PREAMBLE)
        .append(TanStackCodegenConstant.TS_EXPORT_CONST)
        .append(pathConst)
        .append(TanStackCodegenConstant.TS_ASSIGN_QUOTE)
        .append(basePath)
        .append(TanStackCodegenConstant.TS_CLOSE_QUOTE_SEMI);
  }

  /** Appends {@code use<Entity>List} and {@code use<Entity>ById} read hooks. */
  public static void appendQueryHooks(
      final StringBuilder sb, final String entity, final String key, final String pathConst) {
    sb.append(
        String.format(TanStackCodegenConstant.TS_QUERY_HOOKS_TEMPLATE, entity, key, pathConst));
  }

  /** Appends create/update/delete mutation hooks with automatic query invalidation. */
  public static void appendMutationHooks(
      final StringBuilder sb, final String entity, final String key, final String pathConst) {
    sb.append(
        String.format(TanStackCodegenConstant.TS_MUTATION_HOOKS_TEMPLATE, entity, key, pathConst));
  }
}
