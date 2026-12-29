package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.common.constant.EndpointFeatureConstant;
import io.github.natswarchuan.common.util.StringDistanceUtil;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java startup validator verifying {@link AutoRestController#enabledEndpoints()} and {@link
 * AutoRestController#disabledEndpoints()} contain only recognized canonical names, aliases, or
 * functional group tokens, emitting Levenshtein typo suggestions when invalid.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class ControllerEndpointTypoValidatorUtil {

  private ControllerEndpointTypoValidatorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates configured endpoint enable/disable tokens on an {@link AutoRestController}.
   *
   * @param controllerInterface controller interface declaring {@link AutoRestController}
   */
  public static void validateEndpointTokens(final Class<?> controllerInterface) {
    if (Objects.isNull(controllerInterface)) {
      return;
    }
    final AutoRestController ann = controllerInterface.getAnnotation(AutoRestController.class);
    if (Objects.isNull(ann)) {
      return;
    }
    final Set<String> validTokens = collectKnownTokens();
    validateTokenArray(controllerInterface, ann.enabledEndpoints(), validTokens);
    validateTokenArray(controllerInterface, ann.disabledEndpoints(), validTokens);
  }

  /** Checks every configured token against the known canonical/group vocabulary. */
  public static void validateTokenArray(
      final Class<?> controllerInterface, final String[] tokens, final Set<String> validTokens) {
    if (Objects.isNull(tokens)) {
      return;
    }
    for (final String token : tokens) {
      validateSingleToken(controllerInterface, token, validTokens);
    }
  }

  /** Validates one endpoint token and throws a helpful typo suggestion if unrecognized. */
  public static void validateSingleToken(
      final Class<?> controllerInterface, final String rawToken, final Set<String> validTokens) {
    if (Objects.isNull(rawToken)) {
      return;
    }
    final String trimmed = rawToken.trim();
    if (trimmed.isEmpty()) {
      return;
    }
    final String canonical = EndpointFeatureAliasUtil.canonicalizeEndpointName(trimmed);
    if (validTokens.contains(canonical)) {
      return;
    }
    if (validTokens.contains(trimmed.toUpperCase(Locale.ROOT))) {
      return;
    }
    final String suggestion =
        StringDistanceUtil.findClosestMatch(
            trimmed, validTokens, DiagnosticsFailFastConstant.MAX_ENDPOINT_SUGGESTION_DISTANCE);
    if (Objects.nonNull(suggestion)) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_ENDPOINT_TOKEN_INVALID,
          String.format(
              DiagnosticsFailFastConstant.MSG_ENDPOINT_TOKEN_DID_YOU_MEAN,
              controllerInterface.getSimpleName(),
              trimmed,
              suggestion));
    }
    throw new InvalidConfigurationException(
        DiagnosticsFailFastConstant.ERR_ENDPOINT_TOKEN_INVALID,
        String.format(
            DiagnosticsFailFastConstant.MSG_ENDPOINT_TOKEN_UNKNOWN,
            controllerInterface.getSimpleName(),
            trimmed));
  }

  /** Builds the immutable set of canonical endpoint method names and group tags. */
  public static Set<String> collectKnownTokens() {
    final Set<String> tokens = new LinkedHashSet<>();
    addCrudMethodTokens(tokens);
    addEnterpriseAndGroupTokens(tokens);
    return tokens;
  }

  /** Adds standard read, write, and delete canonical endpoint method tokens. */
  public static void addCrudMethodTokens(final Set<String> tokens) {
    tokens.add(EndpointFeatureConstant.METHOD_GET_PAGE);
    tokens.add(EndpointFeatureConstant.METHOD_GET_KEYSET);
    tokens.add(EndpointFeatureConstant.METHOD_GET_ALL);
    tokens.add(EndpointFeatureConstant.METHOD_COUNT);
    tokens.add(EndpointFeatureConstant.METHOD_EXISTS);
    tokens.add(EndpointFeatureConstant.METHOD_DISTINCT);
    tokens.add(EndpointFeatureConstant.METHOD_TOP);
    tokens.add(EndpointFeatureConstant.METHOD_AGGREGATE);
    tokens.add(EndpointFeatureConstant.METHOD_GET_BY_ID);
    tokens.add(EndpointFeatureConstant.METHOD_CREATE);
    tokens.add(EndpointFeatureConstant.METHOD_UPSERT);
    tokens.add(EndpointFeatureConstant.METHOD_BATCH_CREATE);
    tokens.add(EndpointFeatureConstant.METHOD_UPSERT_BATCH);
    tokens.add(EndpointFeatureConstant.METHOD_BATCH_CREATE_CHUNKED);
    tokens.add(EndpointFeatureConstant.METHOD_UPDATE);
    tokens.add(EndpointFeatureConstant.METHOD_PARTIAL_UPDATE);
    tokens.add(EndpointFeatureConstant.METHOD_PATCH_RFC6902);
    tokens.add(EndpointFeatureConstant.METHOD_INCREMENT);
    tokens.add(EndpointFeatureConstant.METHOD_TRANSITION);
    tokens.add(EndpointFeatureConstant.METHOD_DELETE);
    tokens.add(EndpointFeatureConstant.METHOD_BATCH_DELETE);
    tokens.add(EndpointFeatureConstant.METHOD_RESTORE);
    tokens.add(EndpointFeatureConstant.METHOD_BATCH_UPDATE);
    tokens.add(EndpointFeatureConstant.METHOD_CLONE);
  }

  /** Adds analytics, export/import, AI, streaming, schema, sub-resource, and group tokens. */
  public static void addEnterpriseAndGroupTokens(final Set<String> tokens) {
    tokens.add(EndpointFeatureConstant.METHOD_GROUP_BY);
    tokens.add(EndpointFeatureConstant.METHOD_EXPORT_CSV);
    tokens.add(EndpointFeatureConstant.METHOD_EXPORT_JSONL);
    tokens.add(EndpointFeatureConstant.METHOD_IMPORT_CSV);
    tokens.add(EndpointFeatureConstant.METHOD_IMPORT_JSONL);
    tokens.add(EndpointFeatureConstant.METHOD_COMPARE_ENTITY_DIFF);
    tokens.add(EndpointFeatureConstant.METHOD_GET_ENTITY_HEALTH);
    tokens.add(EndpointFeatureConstant.METHOD_STREAM_EVENTS);
    tokens.add(EndpointFeatureConstant.METHOD_GET_AI_CONTEXT);
    tokens.add(EndpointFeatureConstant.METHOD_AI_QUERY);
    tokens.add(EndpointFeatureConstant.METHOD_GET_POLICY_SUMMARY);
    tokens.add(EndpointFeatureConstant.METHOD_GET_METADATA);
    tokens.add(EndpointFeatureConstant.METHOD_GET_SCHEMA_TYPESCRIPT);
    tokens.add(EndpointFeatureConstant.METHOD_GET_SCHEMA_JSON);
    tokens.add(EndpointFeatureConstant.METHOD_GET_SCHEMA_ZOD);
    tokens.add(EndpointFeatureConstant.METHOD_GET_SCHEMA_CLIENT);
    tokens.add(EndpointFeatureConstant.METHOD_GET_SCHEMA_TANSTACK);
    tokens.add(EndpointFeatureConstant.METHOD_NAVIGATE_SUB_RESOURCES);
    tokens.add(EndpointFeatureConstant.GROUP_READ);
    tokens.add(EndpointFeatureConstant.GROUP_WRITE);
    tokens.add(EndpointFeatureConstant.GROUP_DELETE);
    tokens.add(EndpointFeatureConstant.GROUP_BATCH);
    tokens.add(EndpointFeatureConstant.GROUP_ANALYTICS);
    tokens.add(EndpointFeatureConstant.GROUP_AI);
    tokens.add(EndpointFeatureConstant.GROUP_STREAM);
    tokens.add(EndpointFeatureConstant.GROUP_SCHEMA);
    tokens.add(EndpointFeatureConstant.GROUP_SUB_RESOURCE);
  }
}
