package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.dto.AiQueryExecutionResultDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.module.security.dto.FieldMaskingTraversalDto;
import io.github.natswarchuan.module.security.helper.FieldMaskingExecutionHelper;
import io.github.natswarchuan.module.security.util.FieldMaskingGraphUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.policy.helper.HumanPolicyRegistryHelper;
import io.github.natswarchuan.module.security.util.FieldDetachedCopyUtil;
import io.github.natswarchuan.module.security.util.FieldSecurityPolicyUtil;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Collections;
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
   * Produces a detached copy of {@code payload} (skipping unloaded lazy proxies) and applies
   * field-level masking to the copy so managed JPA entities are never mutated in-place.
   *
   * @param <T> payload type
   * @param payload entity, DTO, list, set, map, or page response
   * @return detached, masked payload copy
   */
  public <T> T maskDetachedCopy(final T payload) {
    if (Objects.isNull(payload)) {
      return null;
    }
    return applyMasking(FieldDetachedCopyUtil.createDetachedCopy(payload));
  }

  /**
   * Produces a detached copy of {@code payload} and applies least-privilege anonymous field
   * masking so privileged actor claims never leak sensitive fields onto shared outbound channels.
   *
   * @param <T> payload type
   * @param payload entity, DTO, list, set, map, or page response
   * @return detached, anonymously masked payload copy, or {@code null} when input is null
   */
  public <T> T maskBroadcastDetachedCopy(final T payload) {
    if (Objects.isNull(payload)) {
      return null;
    }
    return applyBroadcastMasking(FieldDetachedCopyUtil.createDetachedCopy(payload));
  }

  /**
   * Applies field-level masking using least-privilege anonymous authorities for shared outbound
   * event broadcasts so privileged actor data never leaks onto multi-subscriber channels.
   *
   * @param <T> payload type
   * @param payload cloned event payload
   * @return masked payload respecting framework masking activation flag
   */
  public <T> T applyBroadcastMasking(final T payload) {
    if (Objects.isNull(payload)) {
      return null;
    }
    if (Objects.isNull(frameworkProperties.getSecurity())) {
      return payload;
    }
    if (!frameworkProperties.getSecurity().isDataMaskingEnabled()) {
      return payload;
    }
    dispatchMaskingByPayloadType(payload, Collections.emptySet());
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
    if (payload instanceof AiQueryExecutionResultDto<?> aiResult) {
      dispatchMaskingByPayloadType(aiResult.getPageData(), userRoles);
      return;
    }
    if (payload instanceof SubResourceTraversalResultDto subResource) {
      dispatchMaskingByPayloadType(subResource.getData(), userRoles);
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
    final FieldMaskingTraversalDto state = FieldMaskingTraversalDto.create(userRoles);
    for (final Object item : items) {
      FieldMaskingGraphUtil.maskObjectGraph(this.executionHelper, item, state);
    }
  }

  /**
   * Inspects declared fields via cached metadata lookups and applies annotation, human-policy, and
   * dynamic database permission masks recursively across expanded child relations.
   *
   * @param target object instance to inspect
   * @param userRoles active caller authorities
   */
  public void maskSingleObject(final Object target, final Set<String> userRoles) {
    FieldMaskingGraphUtil.maskObjectGraph(
        this.executionHelper, target, FieldMaskingTraversalDto.create(userRoles));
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
   * Checks whether caller holds at least one explicitly declared bypass role (fail-closed on empty).
   *
   * @param userRoles caller authority set
   * @param bypassRoles configured bypass roles array
   * @return {@code true} only if caller explicitly matches a bypass role
   */
  public boolean hasAnyBypassRole(final Set<String> userRoles, final String[] bypassRoles) {
    return this.executionHelper.hasAnyBypassRole(userRoles, bypassRoles);
  }

  /**
   * Checks whether the current security principal is permitted to view unmasked values of the
   * specified field path on {@code entityClass}.
   *
   * @param entityClass target domain entity class
   * @param fieldPath attribute or association dot-path
   * @return {@code true} if unmasked viewing is permitted
   */
  public boolean canCallerViewField(final Class<?> entityClass, final String fieldPath) {
    if (Objects.isNull(frameworkProperties.getSecurity())) {
      return true;
    }
    if (!frameworkProperties.getSecurity().isDataMaskingEnabled()) {
      return true;
    }
    return FieldSecurityPolicyUtil.canCallerViewField(entityClass, fieldPath, this.executionHelper);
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
