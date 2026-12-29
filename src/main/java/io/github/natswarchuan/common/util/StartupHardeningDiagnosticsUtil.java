package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless startup hardening validator emitting advisories for risky production flags and
 * rejecting secret reuse between JWT signing and local storage signed downloads.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Slf4j
public final class StartupHardeningDiagnosticsUtil {

  private StartupHardeningDiagnosticsUtil() {
    throw new UnsupportedOperationException(
        io.github.natswarchuan.common.constant.CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Emits security hardening warnings and checks local signing secret isolation at bootstrap. */
  public static void validateAndWarn(final ControllerToApiProperties props) {
    if (Objects.isNull(props)) {
      return;
    }
    warnRiskySecurityFlags(props.getSecurity());
    warnStudioFlag(props);
    validateLocalStorageSecret(props);
    warnClusterRateLimit(props);
  }

  /** Emits warnings for permissive security switches when declarative security is active. */
  public static void warnRiskySecurityFlags(final SecurityPolicyProperties security) {
    if (Objects.isNull(security)) {
      return;
    }
    if (!security.isEnabled()) {
      return;
    }
    if (security.isGraphqlMutationsEnabled()) {
      log.warn(
          SecurityConstant.LOG_WARN_PERMISSIVE_SECURITY_DEFAULT,
          SecurityConstant.STR_GRAPHQL_MUTATIONS_ENABLED,
          Boolean.TRUE);
    }
    if (!security.isRequireJwtTenantClaim()) {
      log.warn(
          SecurityConstant.LOG_WARN_PERMISSIVE_SECURITY_DEFAULT,
          SecurityConstant.STR_REQUIRE_JWT_TENANT_CLAIM,
          Boolean.FALSE);
    }
    if (security.isTrustForwardedHeaders()) {
      log.warn(
          SecurityConstant.LOG_WARN_PERMISSIVE_SECURITY_DEFAULT,
          SecurityConstant.STR_TRUST_FORWARDED_HEADERS,
          Boolean.TRUE);
    }
  }

  /** Emits warning when Developer Live Studio is enabled in the active profile. */
  public static void warnStudioFlag(final ControllerToApiProperties props) {
    if (Objects.isNull(props.getStudio())) {
      return;
    }
    if (props.getStudio().isEnabled()) {
      log.warn(
          SecurityConstant.LOG_WARN_PERMISSIVE_FRAMEWORK_DEFAULT,
          SecurityConstant.STR_STUDIO_ENABLED,
          Boolean.TRUE);
    }
  }

  /** Fails fast if local storage reuses {@code JWT_SECRET}; warns when signing secret is blank. */
  public static void validateLocalStorageSecret(final ControllerToApiProperties props) {
    final FileStorageProperties storage = props.getStorage();
    if (Objects.isNull(storage)) {
      return;
    }
    if (!storage.isEnabled()) {
      return;
    }
    if (!Objects.equals(StorageConstant.PROVIDER_LOCAL, storage.getProvider())) {
      return;
    }
    if (Objects.isNull(storage.getLocal())) {
      return;
    }
    final String localSecret = storage.getLocal().getSigningSecret();
    if (Objects.isNull(localSecret)) {
      log.warn(StorageConstant.ERR_LOCAL_SIGNING_SECRET);
      return;
    }
    if (localSecret.isBlank()) {
      log.warn(StorageConstant.ERR_LOCAL_SIGNING_SECRET);
      return;
    }
    assertNotReusingJwtSecret(props.getSecurity(), localSecret);
  }

  /** Rejects identical signing secrets across JWT authentication and local signed downloads. */
  public static void assertNotReusingJwtSecret(
      final SecurityPolicyProperties security, final String localSecret) {
    if (Objects.isNull(security)) {
      return;
    }
    if (Objects.equals(localSecret, security.getJwtSecret())) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION,
          StorageConstant.ERR_LOCAL_SIGNING_SECRET);
    }
  }

  /** Advises operators when Redis cluster mode is active without distributed auth rate limiting. */
  public static void warnClusterRateLimit(final ControllerToApiProperties props) {
    if (Objects.isNull(props.getCluster())) {
      return;
    }
    if (!props.getCluster().isRedisEnabled()) {
      return;
    }
    if (RateLimitBucketPolicyUtil.isDistributedEnabled(
        RateLimitBucketPolicyUtil.extractPolicy(props))) {
      return;
    }
    log.warn(
        SecurityConstant.LOG_WARN_PERMISSIVE_SECURITY_DEFAULT,
        SecurityConstant.STR_RATE_LIMIT_DISTRIBUTED,
        Boolean.FALSE);
  }
}
