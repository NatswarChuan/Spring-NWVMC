package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.policy.helper.HumanPolicyRegistryHelper;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper inspecting and orchestrating attribute-level data masking across collections, pages, and
 * single domain objects using cached field metadata.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
public final class FieldSecurityMaskingHelper {

  private final ControllerToApiProperties frameworkProperties;
  private final FieldMaskingExecutionHelper executionHelper;

  /**
   * Backward-compatible constructor for tests without dynamic database RBAC injection.
   *
   * @param frameworkProperties configuration properties
   * @param humanPolicyRegistryHelper human policy registry
   */
  public FieldSecurityMaskingHelper(
      final ControllerToApiProperties frameworkProperties,
      final HumanPolicyRegistryHelper humanPolicyRegistryHelper) {
    this(
        frameworkProperties,
        new FieldMaskingExecutionHelper(humanPolicyRegistryHelper, null),
        null);
  }

  /**
   * Container constructor integrating properties, masking execution helper, and DB RBAC provider.
   *
   * @param frameworkProperties configuration properties
   * @param executionHelper field masking execution helper
   * @param databaseRbacProviderHelper optional DB RBAC provider for direct programmatic wiring
   */
  public FieldSecurityMaskingHelper(
      final ControllerToApiProperties frameworkProperties,
      final FieldMaskingExecutionHelper executionHelper,
      final DynamicDatabaseRbacProviderHelper databaseRbacProviderHelper) {
    this.frameworkProperties = resolveProperties(frameworkProperties);
    this.executionHelper = resolveExecutionHelper(executionHelper, databaseRbacProviderHelper);
  }

  /**
   * Ensures non-null properties instance when invoked inside isolated unit tests.
   *
   * @param candidate candidate properties bean
   * @return resolved properties instance
   */
  public ControllerToApiProperties resolveProperties(final ControllerToApiProperties candidate) {
    if (Objects.isNull(candidate)) {
      return new ControllerToApiProperties();
    }
    return candidate;
  }

  /**
   * Ensures non-null execution helper instance.
   *
   * @param candidate injected helper bean
   * @param rbacProvider optional DB RBAC provider fallback
   * @return resolved {@link FieldMaskingExecutionHelper}
   */
  public FieldMaskingExecutionHelper resolveExecutionHelper(
      final FieldMaskingExecutionHelper candidate,
      final DynamicDatabaseRbacProviderHelper rbacProvider) {
    if (Objects.nonNull(candidate)) {
      return candidate;
    }
    return new FieldMaskingExecutionHelper(null, rbacProvider);
  }

  /**
   * Applies field-level data masking to the target payload if masking is enabled.
   *
   * @param <T> payload type
   * @param payload object instance, collection or page
   * @return processed payload with sensitive fields masked where unauthorized
   */
  public <T> T applyMasking(final T payload) {
    if (Objects.isNull(payload)) {
      return null;
    }
    if (Objects.isNull(frameworkProperties.getSecurity())) {
      return payload;
    }
    if (!frameworkProperties.getSecurity().isDataMaskingEnabled()) {
      return payload;
    }
    final Set<String> userRoles = extractUserRoles();
    dispatchMaskingByPayloadType(payload, userRoles);
    return payload;
  }

  /**
   * Dispatches masking logic across page, collection, or singular payload instances.
   *
   * @param <T> payload type
   * @param payload object instance
   * @param userRoles active caller authorities
   */
  public <T> void dispatchMaskingByPayloadType(final T payload, final Set<String> userRoles) {
    if (payload instanceof PageResponse<?> page) {
      maskCollection(page.getContent(), userRoles);
      return;
    }
    if (payload instanceof Collection<?> collection) {
      maskCollection(collection, userRoles);
      return;
    }
    maskSingleObject(payload, userRoles);
  }

  /**
   * Applies masking to every item in a collection.
   *
   * @param items collection of objects
   * @param userRoles active caller authorities
   */
  public void maskCollection(final Collection<?> items, final Set<String> userRoles) {
    if (Objects.isNull(items)) {
      return;
    }
    for (final Object item : items) {
      maskSingleObject(item, userRoles);
    }
  }

  /**
   * Inspects declared fields via cached metadata lookups and applies annotation, human-policy, and
   * dynamic database permission masks.
   *
   * @param target object instance to inspect
   * @param userRoles active caller authorities
   */
  public void maskSingleObject(final Object target, final Set<String> userRoles) {
    if (Objects.isNull(target)) {
      return;
    }
    for (final Field field :
        ReflectionMetadataCacheUtil.resolveAnnotatedFields(target.getClass(), FieldSecurity.class)) {
      this.executionHelper.evaluateAnnotationMask(target, field, userRoles);
    }
    this.executionHelper.evaluateDynamicHierarchyMasks(target, userRoles);
  }

  /**
   * Checks whether caller holds at least one required role.
   *
   * @param userRoles caller authority set
   * @param requiredRoles required roles array
   * @return {@code true} if authorized or empty
   */
  public boolean hasAnyRole(final Set<String> userRoles, final String[] requiredRoles) {
    return this.executionHelper.hasAnyRole(userRoles, requiredRoles);
  }

  /**
   * Extracts user authority names from active runtime security context.
   *
   * @return set of authority strings
   */
  public Set<String> extractUserRoles() {
    return extractUserRoles(null);
  }

  /**
   * Extracts user authority names from active security context.
   *
   * @param auth optional authentication handle
   * @return set of authority strings
   */
  public Set<String> extractUserRoles(final Object auth) {
    return new HashSet<>(SecurityRuntimeBridge.getCurrentAuthorities());
  }
}
