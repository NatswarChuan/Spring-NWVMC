package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.core.annotation.ComputedField;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Objects;

/**
 * Pure Java Fail-Fast startup validator verifying field references declared on {@link ComputedField}
 * entity attributes across inheritance hierarchies during controller proxy registration.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class ComputedFieldFailFastUtil {

  private ComputedFieldFailFastUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Inspects all declared fields across an entity inheritance hierarchy for {@link ComputedField}.
   *
   * @param entityClass root entity class
   */
  public static void validateComputedFieldsInHierarchy(final Class<?> entityClass) {
    Class<?> current = entityClass;
    while (Objects.nonNull(current)) {
      validateDeclaredComputedFields(entityClass, current);
      current = current.getSuperclass();
    }
  }

  /**
   * Validates all {@link ComputedField} annotations declared on a specific class level.
   *
   * @param rootEntityClass leaf entity class inspected at runtime
   * @param currentClass class level currently traversed
   */
  public static void validateDeclaredComputedFields(
      final Class<?> rootEntityClass, final Class<?> currentClass) {
    for (final Field field : currentClass.getDeclaredFields()) {
      validateSingleComputedField(rootEntityClass, field);
    }
  }

  /**
   * Validates a single field when marked with {@link ComputedField}.
   *
   * @param entityClass owning entity class
   * @param field candidate field
   * @throws InvalidConfigurationException when referenced source or collection fields are missing
   */
  public static void validateSingleComputedField(
      final Class<?> entityClass, final Field field) {
    if (!field.isAnnotationPresent(ComputedField.class)) {
      return;
    }
    final ComputedField computed = field.getAnnotation(ComputedField.class);
    if (EnterpriseOperationConstant.COMPUTE_MULTIPLY.equals(computed.operation())) {
      validateMultiplyComputedField(entityClass, field, computed);
      return;
    }
    if (EnterpriseOperationConstant.COMPUTE_SUM_COLLECTION.equals(computed.operation())) {
      validateSumCollectionComputedField(entityClass, field, computed);
      return;
    }
    throw new InvalidConfigurationException(
        DiagnosticsFailFastConstant.ERR_COMPUTED_FIELD_CONFIG,
        String.format(
            DiagnosticsFailFastConstant.MSG_COMPUTED_UNSUPPORTED_OP,
            entityClass.getSimpleName(),
            field.getName(),
            computed.operation()));
  }

  /**
   * Validates source field names for a {@code MULTIPLY} computed property.
   *
   * @param entityClass owning entity class
   * @param field computed target field
   * @param computed {@link ComputedField} annotation metadata
   */
  public static void validateMultiplyComputedField(
      final Class<?> entityClass, final Field field, final ComputedField computed) {
    if (computed.sourceFields().length == CommonConstant.ZERO) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_COMPUTED_FIELD_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_COMPUTED_MULTIPLY_NO_SOURCES,
              entityClass.getSimpleName(),
              field.getName()));
    }
    for (final String sourceField : computed.sourceFields()) {
      assertFieldExists(entityClass, field, sourceField);
    }
  }

  /**
   * Validates parent collection, child item field, and optional subtraction/addition fields.
   *
   * @param entityClass owning entity class
   * @param field computed target field
   * @param computed {@link ComputedField} annotation metadata
   */
  public static void validateSumCollectionComputedField(
      final Class<?> entityClass, final Field field, final ComputedField computed) {
    if (computed.collectionField().isBlank()) {
      throw buildMissingSumMetaException(entityClass, field);
    }
    if (computed.itemField().isBlank()) {
      throw buildMissingSumMetaException(entityClass, field);
    }
    final Field collectionField =
        EntityFailFastValidatorUtil.findFieldInHierarchy(entityClass, computed.collectionField());
    assertFieldExists(entityClass, field, computed.collectionField());
    final String ownerLocation =
        entityClass.getSimpleName() + CommonConstant.DOT_SEPARATOR + field.getName();
    validateCollectionElementField(collectionField, computed.itemField(), ownerLocation);
    assertOptionalFieldExists(entityClass, field, computed.subtractField());
    assertOptionalFieldExists(entityClass, field, computed.addField());
  }

  /**
   * Constructs diagnostic exception for incomplete {@code SUM_COLLECTION} metadata.
   *
   * @param entityClass owning entity class
   * @param field annotated computed field
   * @return configured {@link InvalidConfigurationException}
   */
  public static InvalidConfigurationException buildMissingSumMetaException(
      final Class<?> entityClass, final Field field) {
    return new InvalidConfigurationException(
        DiagnosticsFailFastConstant.ERR_COMPUTED_FIELD_CONFIG,
        String.format(
            DiagnosticsFailFastConstant.MSG_COMPUTED_SUM_MISSING_META,
            entityClass.getSimpleName(),
            field.getName()));
  }

  /**
   * Validates that a parameterized collection's element type contains the summed child item field.
   *
   * @param collectionField declared collection field on parent entity
   * @param itemFieldName numeric field summed on child elements
   * @param ownerLocation formatted {@code Entity.field} label for diagnostics
   */
  public static void validateCollectionElementField(
      final Field collectionField, final String itemFieldName, final String ownerLocation) {
    if (Objects.isNull(collectionField)) {
      return;
    }
    final Type genericType = collectionField.getGenericType();
    if (!(genericType instanceof ParameterizedType parameterized)) {
      return;
    }
    final Type[] typeArguments = parameterized.getActualTypeArguments();
    if (typeArguments.length == CommonConstant.ZERO) {
      return;
    }
    if (!(typeArguments[CommonConstant.ZERO] instanceof Class<?> elementClass)) {
      return;
    }
    if (Objects.isNull(EntityFailFastValidatorUtil.findFieldInHierarchy(elementClass, itemFieldName))) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_COMPUTED_FIELD_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_COMPUTED_FIELD_NOT_FOUND,
              ownerLocation,
              itemFieldName,
              elementClass.getSimpleName()));
    }
  }

  /**
   * Validates an optional sibling attribute name when non-blank.
   *
   * @param entityClass owning entity class
   * @param ownerField annotated computed field
   * @param targetField optional attribute name
   */
  public static void assertOptionalFieldExists(
      final Class<?> entityClass, final Field ownerField, final String targetField) {
    if (Objects.isNull(targetField)) {
      return;
    }
    if (targetField.isBlank()) {
      return;
    }
    assertFieldExists(entityClass, ownerField, targetField);
  }

  /**
   * Asserts that a referenced attribute exists anywhere within the owning entity hierarchy.
   *
   * @param entityClass owning entity class
   * @param ownerField annotated computed field
   * @param targetFieldName required attribute name
   */
  public static void assertFieldExists(
      final Class<?> entityClass, final Field ownerField, final String targetFieldName) {
    if (Objects.isNull(EntityFailFastValidatorUtil.findFieldInHierarchy(entityClass, targetFieldName))) {
      final String ownerLocation =
          entityClass.getSimpleName() + CommonConstant.DOT_SEPARATOR + ownerField.getName();
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_COMPUTED_FIELD_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_COMPUTED_FIELD_NOT_FOUND,
              ownerLocation,
              targetFieldName,
              entityClass.getSimpleName()));
    }
  }
}
