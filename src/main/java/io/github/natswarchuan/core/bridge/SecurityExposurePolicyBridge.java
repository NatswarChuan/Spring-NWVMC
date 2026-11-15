package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java reflection bridge determining public permit-all endpoint visibility based on
 * Secure-by-Default {@code app.framework.studio.enabled} runtime configuration.
 *
 * @author NatswarChuan
 * @version 0.0.2
 * @since 2026-11-15
 */
public final class SecurityExposurePolicyBridge {

  private SecurityExposurePolicyBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves public permit-all endpoint patterns based on Developer Studio exposure policy.
   *
   * @param studioEnabled {@code true} when {@code /system/**} should be publicly reachable
   * @return array of Ant path patterns permitted without authentication
   */
  public static String[] resolvePublicPaths(final boolean studioEnabled) {
    if (studioEnabled) {
      return new String[] {
        SecurityConstant.PATH_API_V1_ALL,
        SecurityConstant.PATH_SYSTEM_ALL,
        SecurityConstant.PATH_WS_ALL,
        SecurityConstant.PATH_ACTUATOR_ALL,
        SecurityConstant.PATH_SWAGGER_UI,
        SecurityConstant.PATH_SWAGGER_HTML,
        SecurityConstant.PATH_API_DOCS,
        SecurityConstant.PATH_ERROR,
        SecurityConstant.PATH_FAVICON
      };
    }
    return new String[] {
      SecurityConstant.PATH_API_V1_ALL,
      SecurityConstant.PATH_WS_ALL,
      SecurityConstant.PATH_ACTUATOR_ALL,
      SecurityConstant.PATH_SWAGGER_UI,
      SecurityConstant.PATH_SWAGGER_HTML,
      SecurityConstant.PATH_API_DOCS,
      SecurityConstant.PATH_ERROR,
      SecurityConstant.PATH_FAVICON
    };
  }

  /**
   * Resolves whether Developer Live Studio is enabled from the HttpSecurity shared
   * ApplicationContext, defaulting securely to {@code false} if unavailable.
   *
   * @param http Spring Security {@code HttpSecurity} builder instance
   * @return {@code true} only when explicitly enabled in configuration
   */
  public static boolean resolveStudioEnabled(final Object http) {
    if (Objects.isNull(http)) {
      return false;
    }
    try {
      final Class<?> appCtxClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_APPLICATION_CONTEXT);
      final Method getSharedObject =
          ReflectionMetadataCacheUtil.resolveMethod(
              http.getClass(), SecurityConstant.METHOD_GET_SHARED_OBJECT, Class.class);
      if (Objects.isNull(getSharedObject)) {
        return false;
      }
      final Object appCtx = getSharedObject.invoke(http, appCtxClass);
      if (Objects.isNull(appCtx)) {
        return false;
      }
      final ControllerToApiProperties props =
          SpringRuntimeBridge.getBean(appCtx, ControllerToApiProperties.class);
      if (Objects.isNull(props)) {
        return false;
      }
      if (Objects.isNull(props.getStudio())) {
        return false;
      }
      return props.getStudio().isEnabled();
    } catch (final Exception ignored) {
      return false;
    }
  }
}
