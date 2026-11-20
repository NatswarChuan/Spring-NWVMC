package io.github.natswarchuan.core.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.EnableNestedSubResource;
import io.github.natswarchuan.common.constant.EndpointFeatureConstant;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper determining whether a specific RESTful method on a controller proxy interface
 * should be registered or filtered out based on {@link AutoRestController#enabledEndpoints()}
 * and {@link AutoRestController#disabledEndpoints()}.
 *
 * <p>Supports selective activation for nested sub-resources via {@link EnableNestedSubResource},
 * {@link AutoRestController#enableNestedSubResources()}, or configuration whitelist.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class EndpointFeatureFilterHelper {

  private final ControllerToApiProperties frameworkProperties;

  public EndpointFeatureFilterHelper() {
    this(new ControllerToApiProperties());
  }

  public EndpointFeatureFilterHelper(final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(frameworkProperties)) {
      this.frameworkProperties = new ControllerToApiProperties();
    } else {
      this.frameworkProperties = frameworkProperties;
    }
  }

  /**
   * Evaluates if target controller method is permitted to be registered into RequestMappingHandlerMapping.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method descriptor
   * @return true if method should be mapped; false if disabled
   */
  public boolean isEndpointEnabled(final Class<?> controllerInterface, final Method method) {
    if (Objects.isNull(controllerInterface)) {
      return true;
    }
    final AutoRestController annotation = controllerInterface.getAnnotation(AutoRestController.class);
    final String methodName = method.getName();

    if (Objects.equals(methodName, EndpointFeatureConstant.METHOD_NAVIGATE_SUB_RESOURCES)) {
      return isSubResourceEndpointPermitted(controllerInterface, annotation);
    }

    if (Objects.isNull(annotation)) {
      return true;
    }

    final String[] disabled = annotation.disabledEndpoints();
    if (isMethodOrGroupMatched(methodName, disabled)) {
      log.debug(CommonConstant.STR_ENDPOINT_METHOD_IS_EXPLICITLY_DISABL, methodName, controllerInterface.getSimpleName());
      return false;
    }

    final String[] enabled = annotation.enabledEndpoints();
    if (enabled.length == 0) {
      return true;
    }

    return isMethodOrGroupMatched(methodName, enabled);
  }

  /**
   * Evaluates if the nested sub-resource navigation endpoint should be enabled.
   *
   * @param controllerInterface controller interface class
   * @param annotation {@link AutoRestController} annotation instance
   * @return true if sub-resource exploration is permitted
   */
  public boolean isSubResourceEndpointPermitted(
      final Class<?> controllerInterface,
      final AutoRestController annotation) {
    final Boolean explicitDecision = evaluateExplicitSubResourceAnnotation(annotation);
    if (Objects.nonNull(explicitDecision)) {
      return explicitDecision;
    }
    if (controllerInterface.isAnnotationPresent(EnableNestedSubResource.class)) {
      return true;
    }

    final String controllerName = controllerInterface.getSimpleName();
    final List<String> whitelist = frameworkProperties.getSubResource().getEnabledEntities();
    for (final String entityPattern : whitelist) {
      if (matchesEntityPattern(controllerName, entityPattern)) {
        return true;
      }
    }

    return frameworkProperties.getSubResource().isEnabledByDefault();
  }

  /**
   * Evaluates explicit enablement or disablement flags on {@link AutoRestController}.
   *
   * @param annotation {@link AutoRestController} annotation instance
   * @return {@link Boolean#TRUE}, {@link Boolean#FALSE}, or {@code null} if not explicitly decided
   */
  public Boolean evaluateExplicitSubResourceAnnotation(final AutoRestController annotation) {
    if (Objects.isNull(annotation)) {
      return null;
    }
    final String[] disabled = annotation.disabledEndpoints();
    if (isMethodOrGroupMatched(EndpointFeatureConstant.METHOD_NAVIGATE_SUB_RESOURCES, disabled)) {
      return Boolean.FALSE;
    }
    if (annotation.enableNestedSubResources()) {
      return Boolean.TRUE;
    }
    final String[] enabled = annotation.enabledEndpoints();
    if (isMethodOrGroupMatched(EndpointFeatureConstant.METHOD_NAVIGATE_SUB_RESOURCES, enabled)) {
      return Boolean.TRUE;
    }
    return null;
  }

  /**
   * Checks whether a controller simple name matches a whitelist pattern entry.
   *
   * @param controllerName controller simple class name
   * @param entityPattern configured pattern entry
   * @return {@code true} if matched
   */
  public boolean matchesEntityPattern(final String controllerName, final String entityPattern) {
    if (Objects.isNull(entityPattern)) {
      return false;
    }
    if (controllerName.startsWith(entityPattern)) {
      return true;
    }
    return controllerName.equalsIgnoreCase(entityPattern);
  }

  /**
   * Evaluates if a given method name or its associated functional group matches any filter patterns.
   *
   * @param methodName target method name
   * @param patterns array of method names or group identifiers
   * @return true if matched
   */
  public boolean isMethodOrGroupMatched(final String methodName, final String[] patterns) {
    if (Objects.isNull(patterns)) {
      return false;
    }
    final Set<String> groupNames = resolveMethodGroups(methodName);
    for (final String pattern : patterns) {
      if (Objects.isNull(pattern)) {
        continue;
      }
      final String trimmed = pattern.trim();
      if (trimmed.equalsIgnoreCase(methodName)) {
        return true;
      }
      if (groupNames.contains(trimmed.toUpperCase())) {
        return true;
      }
    }
    return false;
  }

  /**
   * Resolves the functional groups associated with a standard AutoApiController method.
   *
   * @param methodName target method name
   * @return set of group identifier names
   */
  public Set<String> resolveMethodGroups(final String methodName) {
    final Set<String> groups = new HashSet<>();
    if (isReadMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_READ);
    }
    if (isWriteMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_WRITE);
    }
    if (isDeleteMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_DELETE);
    }
    if (isBatchMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_BATCH);
    }
    if (isAnalyticsMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_ANALYTICS);
    }
    if (isAiMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_AI);
    }
    if (isStreamMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_STREAM);
    }
    if (isSchemaMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_SCHEMA);
      groups.add(EndpointFeatureConstant.GROUP_READ);
    }
    if (isSubResourceMethod(methodName)) {
      groups.add(EndpointFeatureConstant.GROUP_SUB_RESOURCE);
    }
    return groups;
  }

  public boolean isSubResourceMethod(final String methodName) {
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_NAVIGATE_SUB_RESOURCES);
  }

  public boolean isSchemaMethod(final String methodName) {
    if (Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_SCHEMA_TYPESCRIPT)) {
      return true;
    }
    if (Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_SCHEMA_JSON)) {
      return true;
    }
    if (Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_SCHEMA_ZOD)) {
      return true;
    }
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_SCHEMA_CLIENT);
  }

  public boolean isReadMethod(final String methodName) {
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_PAGE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_KEYSET)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_ALL)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_BY_ID)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_COUNT)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_EXISTS)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_DISTINCT)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_TOP)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_METADATA);
  }

  public boolean isWriteMethod(final String methodName) {
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_CREATE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_UPDATE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_PARTIAL_UPDATE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_INCREMENT)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_TRANSITION)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_CLONE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_RESTORE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_BATCH_CREATE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_BATCH_CREATE_CHUNKED)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_BATCH_UPDATE);
  }

  public boolean isDeleteMethod(final String methodName) {
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_DELETE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_BATCH_DELETE);
  }

  public boolean isBatchMethod(final String methodName) {
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_BATCH_CREATE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_BATCH_CREATE_CHUNKED)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_BATCH_UPDATE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_BATCH_DELETE);
  }

  public boolean isAnalyticsMethod(final String methodName) {
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_AGGREGATE)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_GROUP_BY)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_EXPORT_CSV);
  }

  public boolean isAiMethod(final String methodName) {
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_GET_AI_CONTEXT)
        || Objects.equals(methodName, EndpointFeatureConstant.METHOD_AI_QUERY);
  }

  public boolean isStreamMethod(final String methodName) {
    return Objects.equals(methodName, EndpointFeatureConstant.METHOD_STREAM_EVENTS);
  }
}
