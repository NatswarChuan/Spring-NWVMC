package io.github.natswarchuan.module.integration.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant;
import io.github.natswarchuan.module.integration.exception.ThirdPartyIntegrationException;
import io.github.natswarchuan.module.webhook.util.WebhookSsrfGuardUtil;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless SSRF validation and query-string log redaction utility for outbound third-party
 * HTTP integrations.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public final class ThirdPartySsrfGuardUtil {

  private ThirdPartySsrfGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Strips query string tokens before logging outbound URLs to avoid secret leakage. */
  public static String stripUrlQueryForLog(final String rawUrl) {
    if (Objects.isNull(rawUrl)) {
      return CommonConstant.EMPTY_STRING;
    }
    final int qIdx = rawUrl.indexOf(CommonConstant.STR_SYMBOL_20);
    if (qIdx < CommonConstant.ZERO) {
      return rawUrl;
    }
    return rawUrl.substring(CommonConstant.ZERO, qIdx);
  }

  /** Enforces fail-closed SSRF protection unless target host is explicitly allowlisted. */
  public static void assertTargetAllowed(
      final RuntimeContext runtimeContext, final String serviceName, final String targetUrl) {
    if (isHostExplicitlyAllowlisted(runtimeContext, targetUrl)) {
      return;
    }
    try {
      WebhookSsrfGuardUtil.validateRegistrationEndpoint(targetUrl, false);
    } catch (final Exception ex) {
      throw new ThirdPartyIntegrationException(
          serviceName,
          new AccessDeniedBusinessException(
              serviceName, ThirdPartyIntegrationConstant.MSG_OUTBOUND_SSRF_BLOCKED));
    }
  }

  /** Returns {@code true} only when URI host matches {@code outboundSsrfAllowedHosts}. */
  public static boolean isHostExplicitlyAllowlisted(
      final RuntimeContext runtimeContext, final String targetUrl) {
    if (Objects.isNull(runtimeContext)) {
      return false;
    }
    if (Objects.isNull(targetUrl)) {
      return false;
    }
    try {
      final ControllerToApiProperties props =
          runtimeContext.getBean(ControllerToApiProperties.class);
      if (Objects.isNull(props)) {
        return false;
      }
      if (Objects.isNull(props.getSecurity())) {
        return false;
      }
      final List<String> allowed = props.getSecurity().getOutboundSsrfAllowedHosts();
      if (Objects.isNull(allowed)) {
        return false;
      }
      final String host = URI.create(targetUrl.trim()).getHost();
      if (Objects.isNull(host)) {
        return false;
      }
      return allowed.contains(host.toLowerCase(Locale.ROOT));
    } catch (final Exception ex) {
      return false;
    }
  }
}
