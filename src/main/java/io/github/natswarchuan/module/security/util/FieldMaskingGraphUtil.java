package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.module.security.dto.FieldCopyContextDto;
import io.github.natswarchuan.module.security.dto.FieldMaskingTraversalDto;
import io.github.natswarchuan.module.security.helper.FieldMaskingExecutionHelper;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;

/**
 * Pure stateless utility applying cycle-safe recursive {@code @FieldSecurity} masking across root
 * entities, collections, maps, and expanded child relations while skipping unloaded lazy proxies.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class FieldMaskingGraphUtil {

  private FieldMaskingGraphUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Recursively masks a root entity, collection, or map graph using an identity cycle guard.
   *
   * @param executionHelper field masking evaluator
   * @param rawTarget candidate entity, collection, or map
   * @param state active roles and visited identity set
   */
  public static void maskObjectGraph(
      final FieldMaskingExecutionHelper executionHelper,
      final Object rawTarget,
      final FieldMaskingTraversalDto state) {
    if (Objects.isNull(rawTarget)) {
      return;
    }
    if (FieldDetachedCopyUtil.isImmutableOrScalar(rawTarget)) {
      return;
    }
    if (!JpaProxyUnwrapUtil.isLoaded(rawTarget, null)) {
      return;
    }
    final Object target = JpaProxyUnwrapUtil.unwrapIfProxy(rawTarget);
    if (!state.getVisited().add(target)) {
      return;
    }
    if (target instanceof Collection<?> nestedCollection) {
      for (final Object element : nestedCollection) {
        maskObjectGraph(executionHelper, element, state);
      }
      return;
    }
    if (target instanceof Map<?, ?> nestedMap) {
      for (final Object value : nestedMap.values()) {
        maskObjectGraph(executionHelper, value, state);
      }
      return;
    }
    maskEntityFieldsAndRelations(executionHelper, target, state);
  }

  /**
   * Masks annotated and dynamic fields on one unwrapped entity and walks its loaded child fields.
   *
   * @param executionHelper field masking evaluator
   * @param target unwrapped entity or DTO
   * @param state active roles and visited identity set
   */
  public static void maskEntityFieldsAndRelations(
      final FieldMaskingExecutionHelper executionHelper,
      final Object target,
      final FieldMaskingTraversalDto state) {
    final Class<?> targetClass = JpaProxyUnwrapUtil.resolveRealEntityClass(target);
    if (Objects.isNull(targetClass)) {
      return;
    }
    for (final Field field :
        ReflectionMetadataCacheUtil.resolveAnnotatedFields(targetClass, FieldSecurity.class)) {
      executionHelper.evaluateAnnotationMask(target, field, state.getUserRoles());
    }
    executionHelper.evaluateDynamicHierarchyMasks(target, state.getUserRoles());
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      maskNestedFieldValue(
          executionHelper,
          FieldCopyContextDto.builder()
              .source(target)
              .field(field)
              .maskingState(state)
              .build());
    }
  }

  /**
   * Recursively masks complex values held by a single non-static loaded field.
   *
   * @param executionHelper field masking evaluator
   * @param ctx owner object, field descriptor, and traversal state
   */
  public static void maskNestedFieldValue(
      final FieldMaskingExecutionHelper executionHelper, final FieldCopyContextDto ctx) {
    final Field field = ctx.getField();
    if (Modifier.isStatic(field.getModifiers())) {
      return;
    }
    if (!JpaProxyUnwrapUtil.isLoaded(ctx.getSource(), field.getName())) {
      return;
    }
    try {
      field.trySetAccessible();
      final Object value = field.get(ctx.getSource());
      if (Objects.isNull(value)) {
        return;
      }
      if (FieldDetachedCopyUtil.isImmutableOrScalar(value)) {
        return;
      }
      maskObjectGraph(executionHelper, value, ctx.getMaskingState());
    } catch (final IllegalAccessException ex) {
      return;
    }
  }
}
