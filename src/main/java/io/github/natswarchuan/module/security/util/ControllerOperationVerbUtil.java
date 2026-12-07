package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpMethodConstant;
import io.github.natswarchuan.core.annotation.CustomEndpoint;
import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure stateless utility classifying controller proxy operations into {@code READ}, {@code WRITE},
 * or {@code DELETE} action categories by inspecting HTTP mapping annotations ({@code @AutoGet},
 * {@code @AutoDelete}, {@code @CustomEndpoint}, {@code @CustomQuery}) before falling back to
 * conventional CRUD method names.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class ControllerOperationVerbUtil {

  private ControllerOperationVerbUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves normalized RBAC action category ({@code READ}, {@code WRITE}, or {@code DELETE}).
   *
   * @param invokedMethod active controller interface method descriptor (nullable)
   * @param methodName invoked method name
   * @return normalized action category token
   */
  public static String resolveActionCategory(
      final Method invokedMethod, final String methodName) {
    final String annotatedCategory = resolveFromMethodAnnotations(invokedMethod);
    if (Objects.nonNull(annotatedCategory)) {
      return annotatedCategory;
    }
    if (SecurityConstant.DELETE_OPERATIONS.contains(methodName)) {
      return DatabaseRbacConstant.ACTION_DELETE;
    }
    if (SecurityConstant.READ_OPERATIONS.contains(methodName)) {
      return DatabaseRbacConstant.ACTION_READ;
    }
    return DatabaseRbacConstant.ACTION_WRITE;
  }

  /**
   * Resolves whether an invocation represents a read-only operation.
   *
   * @param invokedMethod active controller interface method descriptor (nullable)
   * @param methodName invoked method name
   * @return {@code true} when classified as {@code READ}
   */
  public static boolean isReadOperation(final Method invokedMethod, final String methodName) {
    return Objects.equals(
        DatabaseRbacConstant.ACTION_READ, resolveActionCategory(invokedMethod, methodName));
  }

  /**
   * Resolves whether an invocation represents a delete operation.
   *
   * @param invokedMethod active controller interface method descriptor (nullable)
   * @param methodName invoked method name
   * @return {@code true} when classified as {@code DELETE}
   */
  public static boolean isDeleteOperation(final Method invokedMethod, final String methodName) {
    return Objects.equals(
        DatabaseRbacConstant.ACTION_DELETE, resolveActionCategory(invokedMethod, methodName));
  }

  /**
   * Inspects declarative endpoint annotations on {@code method} to determine HTTP verb category.
   *
   * @param method invoked controller method descriptor (nullable)
   * @return {@code READ}, {@code WRITE}, {@code DELETE}, or {@code null} when absent
   */
  public static String resolveFromMethodAnnotations(final Method method) {
    if (Objects.isNull(method)) {
      return null;
    }
    final CustomEndpoint customEndpoint = method.getAnnotation(CustomEndpoint.class);
    if (Objects.nonNull(customEndpoint)) {
      return mapHttpVerbToken(customEndpoint.httpMethod());
    }
    final CustomQuery customQuery = method.getAnnotation(CustomQuery.class);
    if (Objects.nonNull(customQuery)) {
      return mapCustomQueryAction(customQuery);
    }
    return resolveFromMappingAnnotations(method.getAnnotations());
  }

  /**
   * Maps a {@link CustomQuery} annotation to {@code READ} or {@code WRITE}.
   *
   * @param customQuery annotation instance
   * @return action category
   */
  public static String mapCustomQueryAction(final CustomQuery customQuery) {
    if (customQuery.modifying()) {
      return DatabaseRbacConstant.ACTION_WRITE;
    }
    return DatabaseRbacConstant.ACTION_READ;
  }

  /**
   * Maps an HTTP method token string (e.g., GET, HEAD, DELETE, POST) into action category.
   *
   * @param rawHttpVerb HTTP verb text
   * @return normalized action category
   */
  public static String mapHttpVerbToken(final String rawHttpVerb) {
    if (Objects.isNull(rawHttpVerb)) {
      return DatabaseRbacConstant.ACTION_WRITE;
    }
    final String normalized = rawHttpVerb.trim();
    if (StandardHttpMethodConstant.GET.equalsIgnoreCase(normalized)) {
      return DatabaseRbacConstant.ACTION_READ;
    }
    if (StandardHttpMethodConstant.HEAD.equalsIgnoreCase(normalized)) {
      return DatabaseRbacConstant.ACTION_READ;
    }
    if (StandardHttpMethodConstant.DELETE.equalsIgnoreCase(normalized)) {
      return DatabaseRbacConstant.ACTION_DELETE;
    }
    return DatabaseRbacConstant.ACTION_WRITE;
  }

  /**
   * Resolves HTTP verb category from {@code @Auto*} or Spring MVC mapping annotations.
   *
   * @param annotations declared annotations array
   * @return action category or {@code null} if no mapping annotation matched
   */
  public static String resolveFromMappingAnnotations(final Annotation[] annotations) {
    if (Objects.isNull(annotations)) {
      return null;
    }
    for (final Annotation annotation : annotations) {
      final String mapped = mapSingleAnnotationName(annotation.annotationType().getSimpleName());
      if (Objects.nonNull(mapped)) {
        return mapped;
      }
    }
    return null;
  }

  /**
   * Maps a mapping annotation simple class name into {@code READ}, {@code WRITE}, or {@code DELETE}.
   *
   * @param simpleName annotation simple name
   * @return normalized category or {@code null}
   */
  public static String mapSingleAnnotationName(final String simpleName) {
    if (CommonConstant.STR_AUTO_GET.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_READ;
    }
    if (CommonConstant.STR_GET_MAPPING.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_READ;
    }
    if (CommonConstant.STR_AUTO_DELETE.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_DELETE;
    }
    if (CommonConstant.STR_DELETE_MAPPING.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_DELETE;
    }
    if (CommonConstant.STR_AUTO_POST.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_WRITE;
    }
    if (CommonConstant.STR_AUTO_PUT.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_WRITE;
    }
    if (CommonConstant.STR_AUTO_PATCH.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_WRITE;
    }
    return mapSpringWriteMappingName(simpleName);
  }

  /**
   * Maps Spring MVC write mapping simple names to {@code WRITE}.
   *
   * @param simpleName annotation simple name
   * @return {@code WRITE} or {@code null}
   */
  public static String mapSpringWriteMappingName(final String simpleName) {
    if (CommonConstant.STR_POST_MAPPING.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_WRITE;
    }
    if (CommonConstant.STR_PUT_MAPPING.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_WRITE;
    }
    if (CommonConstant.STR_PATCH_MAPPING.equals(simpleName)) {
      return DatabaseRbacConstant.ACTION_WRITE;
    }
    return null;
  }
}
