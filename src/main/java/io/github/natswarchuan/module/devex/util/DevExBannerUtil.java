package io.github.natswarchuan.module.devex.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.util.FrameworkVersionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.devex.constant.DevExConstant;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless utility rendering the Spring-NWVMC startup welcome banner gated by classpath
 * detection of Springdoc Swagger UI and {@link ControllerToApiProperties#getStudio()}.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class DevExBannerUtil {

  private DevExBannerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Prints the welcome banner with dynamic Swagger UI and Dev Studio availability checks. */
  public static void printWelcomeBanner(
      final Object environment, final ControllerToApiProperties properties) {
    final String port = resolveServerPort(environment);
    final String contextPath = resolveContextPath(environment);

    log.info(DevExConstant.BANNER_LINE);
    if (!shouldHideVersionFingerprint(properties)) {
      log.info(
          DevExConstant.BANNER_TITLE_PREFIX
              + FrameworkVersionUtil.resolveVersion()
              + DevExConstant.BANNER_TITLE_SUFFIX);
    }
    logSwaggerBannerLine(environment, port, contextPath);
    logStudioBannerLine(port, contextPath, properties);
    log.info(DevExConstant.BANNER_TELEMETRY, port, contextPath);
    log.info(DevExConstant.BANNER_SUMMARY);
    log.info(DevExConstant.BANNER_TIP);
    log.info(DevExConstant.BANNER_LINE);
  }

  /** Returns {@code true} when Studio fingerprint suppression hides the framework version. */
  public static boolean shouldHideVersionFingerprint(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return false;
    }
    return properties.getStudio().isHideFrameworkFingerprint();
  }

  /** Backward-compatible 2-arg Swagger banner log helper. */
  public static void logSwaggerBannerLine(final String port, final String contextPath) {
    logSwaggerBannerLine(null, port, contextPath);
  }

  /** Logs Swagger UI URL only when Springdoc is present and not disabled via property. */
  public static void logSwaggerBannerLine(
      final Object environment, final String port, final String contextPath) {
    if (!isSwaggerUiEnabled(environment)) {
      log.info(DevExConstant.BANNER_DOCS_ABSENT);
      return;
    }
    log.info(DevExConstant.BANNER_DOCS, port, contextPath);
  }

  /** Checks classpath presence and {@code springdoc.swagger-ui.enabled} (default {@code true}). */
  public static boolean isSwaggerUiEnabled(final Object environment) {
    if (Objects.isNull(
        ReflectionMetadataCacheUtil.resolveClass(ErrorConstant.CLASS_SPRINGDOC_SWAGGER_UI))) {
      return false;
    }
    if (Objects.isNull(environment)) {
      return true;
    }
    try {
      final Method getProp =
          ReflectionMetadataCacheUtil.resolveMethod(
              environment.getClass(), CommonConstant.STR_GET_PROPERTY, String.class);
      if (Objects.isNull(getProp)) {
        return true;
      }
      final Object raw =
          getProp.invoke(
              environment,
              io.github.natswarchuan.common.constant.BatchCopyConstant.PROP_SPRINGDOC_SWAGGER_ENABLED);
      if (Objects.isNull(raw)) {
        return true;
      }
      return Boolean.parseBoolean(raw.toString().trim());
    } catch (final Exception ignored) {
      return true;
    }
  }

  /** Logs Dev Studio URL when enabled, or concise opt-in instructions when disabled. */
  public static void logStudioBannerLine(
      final String port, final String contextPath, final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      log.info(DevExConstant.BANNER_STUDIO, port, contextPath);
      return;
    }
    if (properties.getStudio().isEnabled()) {
      log.info(DevExConstant.BANNER_STUDIO, port, contextPath);
      return;
    }
    log.info(DevExConstant.BANNER_STUDIO_DISABLED);
  }

  /** Resolves the configured HTTP server port or defaults to 8080. */
  public static String resolveServerPort(final Object environment) {
    if (Objects.isNull(environment)) {
      return DevExConstant.DEFAULT_SERVER_PORT;
    }
    try {
      final Method getPropMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              environment.getClass(), CommonConstant.STR_GET_PROPERTY, String.class);
      if (Objects.isNull(getPropMethod)) {
        return DevExConstant.DEFAULT_SERVER_PORT;
      }
      final Object portObj = getPropMethod.invoke(environment, DevExConstant.PROP_SERVER_PORT);
      if (Objects.isNull(portObj)) {
        return DevExConstant.DEFAULT_SERVER_PORT;
      }
      final String trimmed = portObj.toString().trim();
      if (!trimmed.isEmpty()) {
        return trimmed;
      }
    } catch (final Exception ignored) {
      // Fallback to default port
    }
    return DevExConstant.DEFAULT_SERVER_PORT;
  }

  /** Resolves the configured servlet context path or defaults to empty string. */
  public static String resolveContextPath(final Object environment) {
    if (Objects.isNull(environment)) {
      return CommonConstant.EMPTY_STRING;
    }
    try {
      final Method getPropMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              environment.getClass(), CommonConstant.STR_GET_PROPERTY, String.class);
      if (Objects.isNull(getPropMethod)) {
        return CommonConstant.EMPTY_STRING;
      }
      final Object ctxObj = getPropMethod.invoke(environment, DevExConstant.PROP_CONTEXT_PATH);
      if (Objects.nonNull(ctxObj)) {
        return ctxObj.toString().trim();
      }
    } catch (final Exception ignored) {
      // Fallback to empty string
    }
    return CommonConstant.EMPTY_STRING;
  }
}
