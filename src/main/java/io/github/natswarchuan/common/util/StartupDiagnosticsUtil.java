package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.DevStudioProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.devex.constant.DevExConstant;
import io.github.natswarchuan.module.devex.dto.EntityValidationDiagnosticDto;
import io.github.natswarchuan.module.devex.helper.DeveloperFriendlyDiagnosticsHelper;
import io.github.natswarchuan.module.security.util.DatabaseRbacFailFastValidatorUtil;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java startup utility enforcing Fail-Fast validation of framework configuration properties
 * and automatic ephemeral CSPRNG JWT secret hardening when deployed with production defaults.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class StartupDiagnosticsUtil {

  private StartupDiagnosticsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates bound framework properties at startup and hardens default security secrets in non-demo
   * mode.
   *
   * @param properties bound {@link ControllerToApiProperties} instance
   */
  public static void validateAndHardenProperties(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return;
    }
    validateBasePathAndPageBounds(properties);
    validateQueryGuardrails(properties.getQueryGuardrails());
    validateRateLimitProperties(properties.getSecurity());
    validateAndHardenSecurity(properties.getSecurity(), properties.getStudio());
    StartupHardeningDiagnosticsUtil.validateAndWarn(properties);
  }

  /** Rejects blank {@code basePathPrefix} and out-of-range page-size settings fail-fast. */
  public static void validateBasePathAndPageBounds(final ControllerToApiProperties properties) {
    final String basePath = properties.getBasePathPrefix();
    if (Objects.isNull(basePath)) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_INVALID_PAGE_SIZE);
    }
    if (basePath.isBlank()) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_INVALID_PAGE_SIZE);
    }
    final int defaultSize = properties.getDefaultPageSize();
    final int maxSize = properties.getMaxPageSize();
    if (defaultSize < CommonConstant.ONE) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_INVALID_PAGE_SIZE);
    }
    if (maxSize < CommonConstant.ONE) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_INVALID_PAGE_SIZE);
    }
    if (maxSize > CommonConstant.MAX_PAGE_SIZE) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_INVALID_PAGE_SIZE);
    }
    if (defaultSize > maxSize) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_INVALID_PAGE_SIZE);
    }
  }

  /**
   * Validates positive boundary invariants on runtime query DoS guardrails during startup.
   *
   * @param guardrails query guardrail configuration container (may be null)
   * @throws InvalidConfigurationException when any guardrail ceiling is below 1
   */
  public static void validateQueryGuardrails(
      final io.github.natswarchuan.config.properties.QueryGuardrailProperties guardrails) {
    StartupPropertyValidatorUtil.validateQueryGuardrails(guardrails);
  }

  /** Validates positive rate-limit thresholds and warns when HTTP throttling is disabled. */
  public static void validateRateLimitProperties(final SecurityPolicyProperties security) {
    StartupPropertyValidatorUtil.validateRateLimitProperties(security);
  }

  /**
   * Enforces minimum JWT HMAC secret strength and replaces public default secrets with a CSPRNG
   * ephemeral key when demo token minting is disabled.
   *
   * @param security security policy properties
   * @param studio studio properties determining demo mode
   */
  public static void validateAndHardenSecurity(
      final SecurityPolicyProperties security, final DevStudioProperties studio) {
    if (Objects.isNull(security)) {
      return;
    }
    assertJwtSecretEntropy(security);
    warnPermissiveSecurityDefaults(security);
    if (!Objects.equals(security.getJwtSecret(), SecurityConstant.DEFAULT_JWT_SECRET)) {
      return;
    }
    if (isDemoModeActive(studio)) {
      log.warn(SecurityConstant.LOG_DEMO_JWT_ENDPOINT_ACTIVE);
      return;
    }
    final byte[] randomBytes = new byte[SecurityConstant.EPHEMERAL_SECRET_BYTE_LENGTH];
    new SecureRandom().nextBytes(randomBytes);
    final String ephemeralSecret = Base64.getEncoder().encodeToString(randomBytes);
    security.setJwtSecret(ephemeralSecret);
    log.warn(SecurityConstant.LOG_EPHEMERAL_JWT_SECRET);
  }

  /**
   * Emits startup hardening advisories when declarative security is enabled alongside permissive
   * development-friendly defaults.
   *
   * @param security security policy properties
   */
  public static void warnPermissiveSecurityDefaults(final SecurityPolicyProperties security) {
    if (!security.isEnabled()) {
      return;
    }
    if (!security.isDefaultDenyUnannotatedEntities()) {
      log.warn(
          SecurityConstant.LOG_WARN_PERMISSIVE_SECURITY_DEFAULT,
          SecurityConstant.STR_DEFAULT_DENY_UNANNOTATED,
          Boolean.FALSE);
    }
    if (!security.isRequireAuthenticatedApiPaths()) {
      log.warn(
          SecurityConstant.LOG_WARN_PERMISSIVE_SECURITY_DEFAULT,
          SecurityConstant.STR_REQUIRE_AUTH_API_PATHS,
          Boolean.FALSE);
    }
    final List<String> corsPatterns =
        List.of(OriginPatternUtil.splitOriginsCsv(security.getCorsAllowedOriginPatterns()));
    if (corsPatterns.contains(SecurityConstant.CORS_ALLOWED_ORIGIN_PATTERN_ALL)) {
      log.warn(
          SecurityConstant.LOG_WARN_PERMISSIVE_SECURITY_DEFAULT,
          SecurityConstant.STR_CORS_ALLOWED_ORIGIN_PATTERNS,
          SecurityConstant.CORS_ALLOWED_ORIGIN_PATTERN_ALL);
    }
    if (security.isGraphqlIntrospectionEnabled()) {
      log.warn(
          SecurityConstant.LOG_WARN_PERMISSIVE_SECURITY_DEFAULT,
          SecurityConstant.STR_GRAPHQL_INTROSPECTION_ENABLED,
          Boolean.TRUE);
    }
    if (security.isWebsocketAllowQueryToken()) {
      log.warn(SecurityConstant.LOG_WARN_WS_QUERY_TOKEN_ENABLED);
    }
  }

  /**
   * Verifies configured JWT HMAC secret satisfies RFC 7518 256-bit minimum byte length and rejects
   * blank/whitespace secrets before falling back to any default value.
   *
   * @param security security policy properties
   */
  public static void assertJwtSecretEntropy(final SecurityPolicyProperties security) {
    if (!security.isFailFastWeakJwtSecret()) {
      return;
    }
    final String secret = security.getJwtSecret();
    if (Objects.isNull(secret)) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_WEAK_JWT_SECRET);
    }
    if (secret.isBlank()) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_WEAK_JWT_SECRET);
    }
    final int byteLength = secret.getBytes(StandardCharsets.UTF_8).length;
    if (byteLength < SecurityConstant.MIN_JWT_SECRET_BYTES) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_WEAK_JWT_SECRET);
    }
  }

  /**
   * Returns whether developer demo token issuance or Studio is explicitly enabled.
   *
   * @param studio studio properties instance
   * @return {@code true} when demo token issuance is enabled
   */
  public static boolean isDemoModeActive(final DevStudioProperties studio) {
    if (Objects.isNull(studio)) {
      return false;
    }
    return studio.isDemoTokenEndpointEnabled();
  }

  /**
   * Performs Fail-Fast structural verification on a JPA entity class during controller proxy
   * bootstrap.
   *
   * @param entityClass target entity class
   * @param diagnosticsHelper developer diagnostics helper
   */
  public static void assertEntityCompliant(
      final Class<?> entityClass, final DeveloperFriendlyDiagnosticsHelper diagnosticsHelper) {
    if (Objects.isNull(diagnosticsHelper)) {
      return;
    }
    final EntityValidationDiagnosticDto diagnostic =
        diagnosticsHelper.validateEntityClass(entityClass);
    if (diagnostic.isFullyCompliant()) {
      return;
    }
    final String message =
        String.format(
            DevExConstant.MSG_FAIL_FAST_ENTITY,
            diagnostic.getEntityName(),
            diagnostic.getRecommendedFix());
    throw new InvalidConfigurationException(DevExConstant.ERR_ENTITY_CONFIGURATION, message);
  }

  /**
   * Performs Fail-Fast structural verification on declarative database RBAC entity markers.
   *
   * @param entityClass candidate JPA entity class
   */
  public static void assertDatabaseRbacCompliant(final Class<?> entityClass) {
    DatabaseRbacFailFastValidatorUtil.validateDatabaseRbacAnnotations(entityClass);
  }

  /**
   * Enforces Secure-by-Default surface gating for Developer Live Studio ({@code /system/studio}).
   *
   * @param properties bound framework properties, or {@code null} in isolated controller mocks
   */
  public static void assertStudioEnabled(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return;
    }
    final DevStudioProperties studio = properties.getStudio();
    if (Objects.isNull(studio)) {
      throw new BaseBusinessException(
          StandardHttpStatus.NOT_FOUND,
          I18nContextConstant.KEY_ERR_CONTAINER_404,
          ErrorConstant.MSG_RESOURCE_NOT_FOUND);
    }
    if (!studio.isEnabled()) {
      throw new BaseBusinessException(
          StandardHttpStatus.NOT_FOUND,
          I18nContextConstant.KEY_ERR_CONTAINER_404,
          ErrorConstant.MSG_RESOURCE_NOT_FOUND);
    }
  }

  /**
   * Enforces Secure-by-Default gating on the unauthenticated demo token endpoint ({@code POST
   * /api/v1/auth/token}).
   *
   * @param properties bound framework properties, or {@code null} in isolated controller mocks
   */
  public static void assertDemoTokenEndpointEnabled(
      final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return;
    }
    final DevStudioProperties studio = properties.getStudio();
    if (Objects.isNull(studio)) {
      throw new BaseBusinessException(
          StandardHttpStatus.NOT_FOUND,
          I18nContextConstant.KEY_ERR_CONTAINER_404,
          ErrorConstant.MSG_RESOURCE_NOT_FOUND);
    }
    if (!studio.isDemoTokenEndpointEnabled()) {
      throw new BaseBusinessException(
          StandardHttpStatus.NOT_FOUND,
          I18nContextConstant.KEY_ERR_CONTAINER_404,
          ErrorConstant.MSG_RESOURCE_NOT_FOUND);
    }
  }
}
