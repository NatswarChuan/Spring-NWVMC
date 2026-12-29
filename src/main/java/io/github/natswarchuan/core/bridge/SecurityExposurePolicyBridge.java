package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge determining public permit-all endpoint visibility and retrieving host
 * {@code ApplicationContext} from Spring Security's {@code HttpSecurity}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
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
    return resolvePublicPaths(studioEnabled, true);
  }

  /**
   * Resolves public permit-all endpoint patterns based on Studio visibility and API path policy.
   *
   * @param studioEnabled {@code true} when {@code /system/**} should be publicly reachable
   * @param requireAuthenticatedApiPaths {@code true} to omit blanket permitAll on {@code /api/v1/**}
   * @return array of Ant path patterns permitted without authentication
   */
  public static String[] resolvePublicPaths(
      final boolean studioEnabled, final boolean requireAuthenticatedApiPaths) {
    final List<String> paths = new ArrayList<>();
    if (requireAuthenticatedApiPaths) {
      paths.add(SecurityConstant.PATH_AUTH_ALL);
    } else {
      paths.add(SecurityConstant.PATH_API_V1_ALL);
    }
    if (studioEnabled) {
      paths.add(SecurityConstant.PATH_SYSTEM_ALL);
      paths.add(SecurityConstant.PATH_ACTUATOR_HEALTH);
      paths.add(SecurityConstant.PATH_ACTUATOR_HEALTH_LIVENESS);
      paths.add(SecurityConstant.PATH_ACTUATOR_HEALTH_READINESS);
      paths.add(SecurityConstant.PATH_ACTUATOR_INFO);
    } else {
      paths.add(SecurityConstant.PATH_ACTUATOR_HEALTH);
      paths.add(SecurityConstant.PATH_ACTUATOR_HEALTH_LIVENESS);
      paths.add(SecurityConstant.PATH_ACTUATOR_HEALTH_READINESS);
    }
    paths.add(SecurityConstant.PATH_WS_CONNECT_ALL);
    if (!requireAuthenticatedApiPaths) {
      paths.add(SecurityConstant.PATH_WS_ALL);
    }
    if (shouldExposeSwaggerPublicly(studioEnabled, requireAuthenticatedApiPaths)) {
      paths.add(SecurityConstant.PATH_SWAGGER_UI);
      paths.add(SecurityConstant.PATH_SWAGGER_HTML);
      paths.add(SecurityConstant.PATH_API_DOCS);
    }
    paths.add(SecurityConstant.PATH_ERROR);
    paths.add(SecurityConstant.PATH_FAVICON);
    paths.add(SecurityConstant.PATH_STORAGE_SIGNED_DOWNLOAD);
    return paths.toArray(new String[CommonConstant.ZERO]);
  }

  /** Exposes Swagger/OpenAPI endpoints publicly only when Studio is enabled or APIs are open. */
  public static boolean shouldExposeSwaggerPublicly(
      final boolean studioEnabled, final boolean requireAuthenticatedApiPaths) {
    if (studioEnabled) {
      return true;
    }
    return !requireAuthenticatedApiPaths;
  }

  /**
   * Resolves whether Developer Live Studio is enabled from HttpSecurity, defaulting to {@code false}.
   *
   * @param http Spring Security {@code HttpSecurity} builder instance
   * @return {@code true} only when explicitly enabled in configuration
   */
  public static boolean resolveStudioEnabled(final Object http) {
    final ControllerToApiProperties props = resolveFrameworkProperties(http);
    if (Objects.isNull(props)) {
      return false;
    }
    if (Objects.isNull(props.getStudio())) {
      return false;
    }
    return props.getStudio().isEnabled();
  }

  /**
   * Resolves whether {@code /api/v1/**} requires filter-level authentication instead of blanket
   * {@code permitAll}, failing closed to {@code true} when properties are unavailable.
   *
   * @param http Spring Security {@code HttpSecurity} builder instance
   * @return {@code true} when blanket filter permitAll should be omitted for API paths
   */
  public static boolean resolveRequireAuthenticatedApiPaths(final Object http) {
    final ControllerToApiProperties props = resolveFrameworkProperties(http);
    if (Objects.isNull(props)) {
      return true;
    }
    if (Objects.isNull(props.getSecurity())) {
      return true;
    }
    return props.getSecurity().isRequireAuthenticatedApiPaths();
  }

  /**
   * Resolves {@link ControllerToApiProperties} from the {@code HttpSecurity} shared context.
   *
   * @param http Spring Security {@code HttpSecurity} builder instance
   * @return bound properties or {@code null}
   */
  public static ControllerToApiProperties resolveFrameworkProperties(final Object http) {
    final Object appCtx = resolveApplicationContext(http);
    if (Objects.isNull(appCtx)) {
      return null;
    }
    return SpringRuntimeBridge.getBean(appCtx, ControllerToApiProperties.class);
  }

  /**
   * Extracts the shared {@code ApplicationContext} from a Spring Security {@code HttpSecurity}
   * builder reflectively.
   *
   * @param http Spring Security {@code HttpSecurity} builder instance
   * @return host {@code ApplicationContext} or {@code null}
   */
  public static Object resolveApplicationContext(final Object http) {
    if (Objects.isNull(http)) {
      return null;
    }
    try {
      final Class<?> appCtxClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_APPLICATION_CONTEXT);
      final Method getSharedObject =
          ReflectionMetadataCacheUtil.resolveMethod(
              http.getClass(), SecurityConstant.METHOD_GET_SHARED_OBJECT, Class.class);
      if (Objects.isNull(getSharedObject)) {
        return null;
      }
      return getSharedObject.invoke(http, appCtxClass);
    } catch (final Exception ex) {
      log.warn(LogConstant.LOG_WARN_EXPOSURE_POLICY_FALLBACK, ex.getMessage(), ex);
      return null;
    }
  }
}
