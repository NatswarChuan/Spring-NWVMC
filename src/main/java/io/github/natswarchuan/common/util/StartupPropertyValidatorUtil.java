package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.QueryGuardrailConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.QueryGuardrailProperties;
import io.github.natswarchuan.config.properties.RateLimitPolicyProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless startup validator enforcing positive bounds on query DoS guardrails and HTTP
 * rate-limit policies.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Slf4j
public final class StartupPropertyValidatorUtil {

  private StartupPropertyValidatorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Validates positive boundary invariants on runtime query DoS guardrails during startup. */
  public static void validateQueryGuardrails(final QueryGuardrailProperties guardrails) {
    if (Objects.isNull(guardrails)) {
      return;
    }
    assertPositive(
        guardrails.getMaxJoinDepth(), QueryGuardrailConstant.MSG_INVALID_MAX_JOIN_DEPTH);
    assertPositive(
        guardrails.getMaxFilterCriteria(),
        QueryGuardrailConstant.MSG_INVALID_MAX_FILTER_CRITERIA);
    assertPositive(
        guardrails.getMaxPageSize(), QueryGuardrailConstant.MSG_INVALID_GUARDRAIL_PAGE_SIZE);
    assertPositive(
        guardrails.getMaxUnpagedFetchLimit(),
        QueryGuardrailConstant.MSG_INVALID_MAX_UNPAGED_FETCH_LIMIT);
  }

  /** Asserts that a single guardrail integer threshold is at least {@code 1}. */
  public static void assertPositive(final int value, final String errorMessage) {
    if (value < QueryGuardrailConstant.MIN_GUARDRAIL_LIMIT) {
      throw new InvalidConfigurationException(
          QueryGuardrailConstant.ERR_INVALID_GUARDRAIL_LIMIT, errorMessage);
    }
  }

  /** Validates positive rate-limit thresholds, proxy hop bounds, and warns on permissive flags. */
  public static void validateRateLimitProperties(final SecurityPolicyProperties security) {
    if (Objects.isNull(security)) {
      return;
    }
    validateTrustedProxyHops(security);
    final RateLimitPolicyProperties rateLimit = security.getRateLimit();
    if (Objects.isNull(rateLimit)) {
      return;
    }
    if (!rateLimit.isEnabled()) {
      log.warn(SecurityConstant.LOG_WARN_RATE_LIMIT_DISABLED);
      return;
    }
    assertRateLimitPositive(rateLimit.getGeneralPerSecond());
    assertRateLimitPositive(rateLimit.getAuthPerSecond());
    assertRateLimitPositive(rateLimit.getCacheMaxSize());
  }

  /** Rejects {@code trustedProxyHops < 1} at startup and warns when forwarded headers are trusted. */
  public static void validateTrustedProxyHops(final SecurityPolicyProperties security) {
    if (security.getTrustedProxyHops() < CommonConstant.ONE) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION,
          SecurityConstant.MSG_INVALID_TRUSTED_PROXY_HOPS);
    }
    if (security.isTrustForwardedHeaders()) {
      log.warn(SecurityConstant.LOG_WARN_TRUST_FORWARDED_HEADERS, security.getTrustedProxyHops());
    }
  }

  /** Rejects non-positive rate-limit policy numbers fail-fast. */
  public static void assertRateLimitPositive(final long value) {
    if (value < CommonConstant.ONE) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION,
          SecurityConstant.MSG_INVALID_RATE_LIMIT_CONFIG);
    }
  }
}
