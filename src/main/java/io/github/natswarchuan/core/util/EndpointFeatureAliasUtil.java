package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EndpointFeatureConstant;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java utility normalizing legacy short endpoint identifiers (such as {@code "delete"},
 * {@code "partialUpdate"}, {@code "aiQuery"}) to canonical {@code AutoApiController} method names
 * and classifying endpoint functional groups.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class EndpointFeatureAliasUtil {

  private EndpointFeatureAliasUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Canonicalizes a configured endpoint filter token or method name for consistent comparison. */
  public static String canonicalizeEndpointName(final String rawName) {
    if (Objects.isNull(rawName)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String lower = rawName.trim().toLowerCase(Locale.ROOT);
    final String resolved = buildAliasLookup().get(lower);
    if (Objects.nonNull(resolved)) {
      return resolved;
    }
    return rawName.trim();
  }

  /** Builds immutable lowercase-to-canonical method mapping preserving 0.1.x short names. */
  public static Map<String, String> buildAliasLookup() {
    return Map.ofEntries(
        Map.entry(
            EndpointFeatureConstant.ALIAS_GET_KEYSET, EndpointFeatureConstant.METHOD_GET_KEYSET),
        Map.entry(EndpointFeatureConstant.ALIAS_DISTINCT, EndpointFeatureConstant.METHOD_DISTINCT),
        Map.entry(EndpointFeatureConstant.ALIAS_TOP, EndpointFeatureConstant.METHOD_TOP),
        Map.entry(
            EndpointFeatureConstant.ALIAS_BATCH_CREATE,
            EndpointFeatureConstant.METHOD_BATCH_CREATE),
        Map.entry(
            EndpointFeatureConstant.ALIAS_BATCH_CREATE_CHUNKED,
            EndpointFeatureConstant.METHOD_BATCH_CREATE_CHUNKED),
        Map.entry(
            EndpointFeatureConstant.ALIAS_PARTIAL_UPDATE,
            EndpointFeatureConstant.METHOD_PARTIAL_UPDATE),
        Map.entry(EndpointFeatureConstant.ALIAS_INCREMENT, EndpointFeatureConstant.METHOD_INCREMENT),
        Map.entry(
            EndpointFeatureConstant.ALIAS_TRANSITION, EndpointFeatureConstant.METHOD_TRANSITION),
        Map.entry(EndpointFeatureConstant.ALIAS_DELETE, EndpointFeatureConstant.METHOD_DELETE),
        Map.entry(EndpointFeatureConstant.ALIAS_RESTORE, EndpointFeatureConstant.METHOD_RESTORE),
        Map.entry(
            EndpointFeatureConstant.ALIAS_BATCH_UPDATE,
            EndpointFeatureConstant.METHOD_BATCH_UPDATE),
        Map.entry(EndpointFeatureConstant.ALIAS_CLONE, EndpointFeatureConstant.METHOD_CLONE),
        Map.entry(EndpointFeatureConstant.ALIAS_GROUP_BY, EndpointFeatureConstant.METHOD_GROUP_BY),
        Map.entry(EndpointFeatureConstant.ALIAS_AI_QUERY, EndpointFeatureConstant.METHOD_AI_QUERY));
  }

  /**
   * Evaluates whether a method name or its associated functional groups match any filter patterns.
   *
   * @param methodName candidate endpoint method name
   * @param patterns configured method names or functional group tokens
   * @return {@code true} if matched
   */
  public static boolean isMethodOrGroupMatched(final String methodName, final String[] patterns) {
    if (Objects.isNull(patterns)) {
      return false;
    }
    final String canonicalMethod = canonicalizeEndpointName(methodName);
    final Set<String> groupNames = resolveMethodGroups(canonicalMethod);
    for (final String pattern : patterns) {
      if (Objects.isNull(pattern)) {
        continue;
      }
      final String trimmed = pattern.trim();
      final String canonicalPattern = canonicalizeEndpointName(trimmed);
      if (canonicalPattern.equalsIgnoreCase(canonicalMethod)) {
        return true;
      }
      if (groupNames.contains(trimmed.toUpperCase(Locale.ROOT))) {
        return true;
      }
    }
    return false;
  }

  /**
   * Resolves all functional group identifiers matching an {@code AutoApiController} method name.
   *
   * @param methodName method name or alias
   * @return set of uppercase functional group tags
   */
  public static Set<String> resolveMethodGroups(final String methodName) {
    final String canonical = canonicalizeEndpointName(methodName);
    final Set<String> groups = new HashSet<>();
    if (isReadMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_READ);
    }
    if (isWriteMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_WRITE);
    }
    if (isDeleteMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_DELETE);
    }
    if (isBatchMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_BATCH);
    }
    if (isAnalyticsMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_ANALYTICS);
    }
    if (isAiMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_AI);
    }
    if (isStreamMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_STREAM);
    }
    if (isSchemaMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_SCHEMA);
      groups.add(EndpointFeatureConstant.GROUP_READ);
    }
    if (isSubResourceMethod(canonical)) {
      groups.add(EndpointFeatureConstant.GROUP_SUB_RESOURCE);
    }
    return groups;
  }

  /** Checks whether method belongs to nested sub-resource navigation. */
  public static boolean isSubResourceMethod(final String methodName) {
    return Objects.equals(
        canonicalizeEndpointName(methodName), EndpointFeatureConstant.METHOD_NAVIGATE_SUB_RESOURCES);
  }

  /** Checks whether method belongs to schema generation endpoints. */
  public static boolean isSchemaMethod(final String methodName) {
    final String canonical = canonicalizeEndpointName(methodName);
    return Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_SCHEMA_TYPESCRIPT)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_SCHEMA_JSON)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_SCHEMA_ZOD)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_SCHEMA_CLIENT)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_SCHEMA_TANSTACK);
  }

  /** Checks whether method belongs to read-only query endpoints. */
  public static boolean isReadMethod(final String methodName) {
    final String canonical = canonicalizeEndpointName(methodName);
    return Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_PAGE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_KEYSET)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_ALL)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_BY_ID)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_COUNT)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_EXISTS)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_DISTINCT)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_TOP)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_COMPARE_ENTITY_DIFF)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_POLICY_SUMMARY)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_ENTITY_HEALTH)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_METADATA);
  }

  /** Checks whether method belongs to single or batch write operations. */
  public static boolean isWriteMethod(final String methodName) {
    final String canonical = canonicalizeEndpointName(methodName);
    return Objects.equals(canonical, EndpointFeatureConstant.METHOD_CREATE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_UPSERT)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_UPDATE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_PARTIAL_UPDATE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_PATCH_RFC6902)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_INCREMENT)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_TRANSITION)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_CLONE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_RESTORE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_BATCH_CREATE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_UPSERT_BATCH)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_BATCH_CREATE_CHUNKED)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_IMPORT_CSV)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_IMPORT_JSONL)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_BATCH_UPDATE);
  }

  /** Checks whether method belongs to delete endpoints. */
  public static boolean isDeleteMethod(final String methodName) {
    final String canonical = canonicalizeEndpointName(methodName);
    return Objects.equals(canonical, EndpointFeatureConstant.METHOD_DELETE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_BATCH_DELETE);
  }

  /** Checks whether method belongs to batch bulk operations. */
  public static boolean isBatchMethod(final String methodName) {
    final String canonical = canonicalizeEndpointName(methodName);
    return Objects.equals(canonical, EndpointFeatureConstant.METHOD_BATCH_CREATE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_UPSERT_BATCH)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_BATCH_CREATE_CHUNKED)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_IMPORT_CSV)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_IMPORT_JSONL)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_BATCH_UPDATE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_BATCH_DELETE);
  }

  /** Checks whether method belongs to BI analytics or export endpoints. */
  public static boolean isAnalyticsMethod(final String methodName) {
    final String canonical = canonicalizeEndpointName(methodName);
    return Objects.equals(canonical, EndpointFeatureConstant.METHOD_AGGREGATE)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_DISTINCT)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_TOP)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_GROUP_BY)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_EXPORT_JSONL)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_EXPORT_CSV);
  }

  /** Checks whether method belongs to AI query or context endpoints. */
  public static boolean isAiMethod(final String methodName) {
    final String canonical = canonicalizeEndpointName(methodName);
    return Objects.equals(canonical, EndpointFeatureConstant.METHOD_GET_AI_CONTEXT)
        || Objects.equals(canonical, EndpointFeatureConstant.METHOD_AI_QUERY);
  }

  /** Checks whether method belongs to SSE real-time streaming. */
  public static boolean isStreamMethod(final String methodName) {
    return Objects.equals(
        canonicalizeEndpointName(methodName), EndpointFeatureConstant.METHOD_STREAM_EVENTS);
  }

  /**
   * Resolves custom basePath from either {@link AutoRestController#basePath()} or {@link
   * AutoRestController#path()}, failing fast when both are non-blank and unequal.
   *
   * @param annotation active annotation instance (nullable)
   * @param controllerInterface declaring controller interface
   * @return trimmed custom base path or {@code null}
   */
  public static String resolveCustomBasePath(
      final AutoRestController annotation, final Class<?> controllerInterface) {
    if (Objects.isNull(annotation)) {
      return null;
    }
    final String basePathAttr = trimNonBlank(annotation.basePath());
    final String pathAttr = trimNonBlank(annotation.path());
    if (Objects.isNull(basePathAttr)) {
      return pathAttr;
    }
    if (Objects.isNull(pathAttr)) {
      return basePathAttr;
    }
    if (!Objects.equals(basePathAttr, pathAttr)) {
      throw new InvalidConfigurationException(
          CommonConstant.ERR_CONFLICTING_BASE_PATH,
          String.format(
              CommonConstant.MSG_CONFLICTING_BASE_PATH,
              pathAttr,
              basePathAttr,
              controllerInterface.getName()));
    }
    return basePathAttr;
  }

  /** Returns trimmed string when non-blank, otherwise {@code null}. */
  public static String trimNonBlank(final String candidate) {
    if (Objects.isNull(candidate)) {
      return null;
    }
    final String trimmed = candidate.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed;
  }
}
