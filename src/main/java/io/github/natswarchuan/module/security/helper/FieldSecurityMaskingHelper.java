package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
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
import java.util.Optional;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper responsible for inspecting and applying declarative field-level data masking on sensitive
 * entity and DTO attributes based on active user authorities, accelerated by {@link
 * ReflectionMetadataCacheUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
public final class FieldSecurityMaskingHelper {

  private final ControllerToApiProperties frameworkProperties;
  private final HumanPolicyRegistryHelper humanPolicyRegistryHelper;

  /**
   * Primary constructor with injected configuration properties and human policy registry.
   *
   * @param frameworkProperties configuration properties
   * @param humanPolicyRegistryHelper human policy registry
   */
  public FieldSecurityMaskingHelper(
      final ControllerToApiProperties frameworkProperties,
      final HumanPolicyRegistryHelper humanPolicyRegistryHelper) {
    if (Objects.isNull(frameworkProperties)) {
      this.frameworkProperties = new ControllerToApiProperties();
    } else {
      this.frameworkProperties = frameworkProperties;
    }
    this.humanPolicyRegistryHelper = humanPolicyRegistryHelper;
  }

  /**
   * Applies field-level data masking to the target payload if masking is enabled.
   *
   * @param <T> payload type
   * @param payload object instance, collection or page
   * @return the processed payload with sensitive fields masked where unauthorized
   */
  public <T> T applyMasking(final T payload) {
    if (Objects.isNull(payload)) {
      return null;
    }
    if (Objects.isNull(frameworkProperties)) {
      return payload;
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
   * Dispatches masking logic depending on whether the payload is a page, collection, or singular
   * instance.
   *
   * @param <T> payload type
   * @param payload object instance
   * @param userRoles active caller roles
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
   * @param userRoles active caller roles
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
   * Inspects all declared fields of a target instance using O(1) cached hierarchy fields and
   * applies configured masks.
   *
   * @param target object instance to inspect
   * @param userRoles active caller roles
   */
  public void maskSingleObject(final Object target, final Set<String> userRoles) {
    if (Objects.isNull(target)) {
      return;
    }
    final Class<?> targetClass = target.getClass();
    for (final Field field :
        ReflectionMetadataCacheUtil.resolveAnnotatedFields(targetClass, FieldSecurity.class)) {
      evaluateAnnotationMask(target, field, field.getAnnotation(FieldSecurity.class), userRoles);
    }
    if (Objects.isNull(humanPolicyRegistryHelper)) {
      return;
    }
    if (humanPolicyRegistryHelper.resolvePolicy(targetClass).isEmpty()) {
      return;
    }
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      evaluateHumanPolicyMask(target, field, userRoles);
    }
  }

  /**
   * Evaluates field security annotation and mutates field value if user lacks view roles.
   *
   * @param target object containing the field
   * @param field reflection field descriptor
   * @param userRoles active caller roles
   */
  public void evaluateAndMaskField(
      final Object target, final Field field, final Set<String> userRoles) {
    final FieldSecurity annotation = field.getAnnotation(FieldSecurity.class);
    if (Objects.nonNull(annotation)) {
      evaluateAnnotationMask(target, field, annotation, userRoles);
      return;
    }
    evaluateHumanPolicyMask(target, field, userRoles);
  }

  /**
   * Evaluates and applies `@FieldSecurity` annotation masking when caller lacks required roles.
   *
   * @param target target instance
   * @param field target field
   * @param annotation FieldSecurity annotation
   * @param userRoles caller roles
   */
  public void evaluateAnnotationMask(
      final Object target,
      final Field field,
      final FieldSecurity annotation,
      final Set<String> userRoles) {
    if (hasAnyRole(userRoles, annotation.viewRoles())) {
      return;
    }
    try {
      field.trySetAccessible();
      applyMaskToField(target, field, annotation);
    } catch (final IllegalAccessException ex) {
      log.warn(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
    }
  }

  /**
   * Evaluates and applies `@HumanPolicy` masking when caller lacks required roles.
   *
   * @param target target instance
   * @param field target field
   * @param userRoles caller roles
   */
  public void evaluateHumanPolicyMask(
      final Object target, final Field field, final Set<String> userRoles) {
    if (Objects.isNull(humanPolicyRegistryHelper)) {
      return;
    }
    final Optional<HumanFieldMaskPolicyDto> maskOpt =
        humanPolicyRegistryHelper.resolveFieldMask(target.getClass(), field.getName());
    if (maskOpt.isEmpty()) {
      return;
    }
    final HumanFieldMaskPolicyDto maskDto = maskOpt.get();
    if (hasAnyRole(userRoles, maskDto.getViewRoles().toArray(new String[0]))) {
      return;
    }
    try {
      field.trySetAccessible();
      applyHumanPolicyMaskToField(target, field, maskDto);
    } catch (final IllegalAccessException ex) {
      log.warn(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
    }
  }

  /**
   * Applies masking or nullification based on declarative human policy definition.
   *
   * @param target object instance
   * @param field target reflection field
   * @param maskDto mask policy DTO
   * @throws IllegalAccessException if field modification is denied
   */
  public void applyHumanPolicyMaskToField(
      final Object target, final Field field, final HumanFieldMaskPolicyDto maskDto)
      throws IllegalAccessException {
    if (maskDto.isNullifyInsteadOfMask()) {
      field.set(target, null);
      return;
    }
    if (field.getType().equals(String.class)) {
      field.set(target, maskDto.getMaskPattern());
      return;
    }
    field.set(target, null);
  }

  /**
   * Sets masked replacement value or nullifies field based on annotation configuration.
   *
   * @param target object instance
   * @param field target reflection field
   * @param annotation security annotation containing masking instructions
   * @throws IllegalAccessException if field modification is denied
   */
  public void applyMaskToField(
      final Object target, final Field field, final FieldSecurity annotation)
      throws IllegalAccessException {
    if (annotation.nullifyInsteadOfMask()) {
      field.set(target, null);
      return;
    }
    if (field.getType().equals(String.class)) {
      field.set(target, annotation.maskPattern());
      return;
    }
    field.set(target, null);
  }

  /**
   * Checks whether the user holds at least one required role.
   *
   * @param userRoles set of active user roles
   * @param requiredRoles array of authorized roles
   * @return {@code true} if authorized or if requiredRoles is empty
   */
  public boolean hasAnyRole(final Set<String> userRoles, final String[] requiredRoles) {
    if (Objects.isNull(requiredRoles)) {
      return true;
    }
    if (requiredRoles.length == CommonConstant.ZERO) {
      return true;
    }
    for (final String role : requiredRoles) {
      if (userRoles.contains(role)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Extracts user role names from the active security context.
   *
   * @return set of authority/role strings
   */
  public Set<String> extractUserRoles() {
    return extractUserRoles(null);
  }

  /**
   * Extracts user role names from the active Spring Security authentication token.
   *
   * @param auth active authentication token
   * @return set of authority/role strings
   */
  public Set<String> extractUserRoles(final Object auth) {
    return new HashSet<>(SecurityRuntimeBridge.getCurrentAuthorities());
  }
}
