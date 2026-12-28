package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DatabaseSchemaConstant;
import io.github.natswarchuan.core.annotation.AutoCode;
import io.github.natswarchuan.core.annotation.ComputedField;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.module.security.constant.TenantConstant;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import java.lang.reflect.Field;
import java.util.Objects;

/**
 * Pure stateless utility enforcing mass-assignment immutability guards and primitive zero-value
 * protection during partial entity updates and cloning.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class EntityPropertyGuardUtil {

  private EntityPropertyGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether a property name is a framework-managed immutable identity, versioning, tenancy,
   * soft-delete, or audit attribute that must never be overwritten from client payloads.
   *
   * @param propertyName attribute name
   * @return {@code true} when modification from external payloads is forbidden
   */
  public static boolean isImmutableSystemProperty(final String propertyName) {
    if (isCoreIdentityProperty(propertyName)) {
      return true;
    }
    return isAuditTrailProperty(propertyName);
  }

  /**
   * Checks whether a property belongs to core identity, versioning, or default tenant metadata.
   *
   * @param propertyName attribute name
   * @return {@code true} if core immutable property
   */
  public static boolean isCoreIdentityProperty(final String propertyName) {
    if (Objects.equals(propertyName, CommonConstant.PROPERTY_CLASS)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_ID)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_DELETED)) {
      return true;
    }
    if (Objects.equals(propertyName, DatabaseSchemaConstant.COL_VERSION)) {
      return true;
    }
    return Objects.equals(propertyName, TenantConstant.DEFAULT_TENANT_FIELD);
  }

  /**
   * Checks whether a property belongs to lifecycle audit metadata.
   *
   * @param propertyName attribute name
   * @return {@code true} if audit timestamp or principal attribute
   */
  public static boolean isAuditTrailProperty(final String propertyName) {
    if (Objects.equals(propertyName, CommonConstant.FIELD_CREATED_AT)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_UPDATED_AT)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_CREATED_BY)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_UPDATED_BY)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_DELETED_AT)) {
      return true;
    }
    return Objects.equals(propertyName, CommonConstant.FIELD_DELETED_BY);
  }

  /**
   * Checks whether a target entity property is protected against mass assignment via entity or
   * field security, tenancy, persistence identity, or server-computed annotations.
   *
   * @param targetClass target entity class
   * @param propertyName candidate attribute name
   * @return {@code true} if mass-assignment overwrite must be blocked
   */
  public static boolean isProtectedByEntityAnnotation(
      final Class<?> targetClass, final String propertyName) {
    if (Objects.isNull(targetClass)) {
      return false;
    }
    if (isProtectedTypeMetadataField(targetClass, propertyName)) {
      return true;
    }
    final Field field = PureJavaBeanAccessorUtil.findField(targetClass, propertyName);
    if (Objects.isNull(field)) {
      return false;
    }
    return isProtectedAnnotatedField(field);
  }

  /**
   * Checks class-level {@link MultiTenant} and {@link EntitySecurity} ownership fields across the
   * class hierarchy.
   *
   * @param targetClass entity class
   * @param propertyName property name
   * @return {@code true} when matching custom tenant or owner column
   */
  public static boolean isProtectedTypeMetadataField(
      final Class<?> targetClass, final String propertyName) {
    Class<?> cursor = targetClass;
    while (Objects.nonNull(cursor)) {
      if (matchesTypeSecurityField(cursor, propertyName)) {
        return true;
      }
      cursor = cursor.getSuperclass();
    }
    return false;
  }

  /**
   * Checks {@link MultiTenant#tenantField()} and {@link EntitySecurity#ownerField()} on one class.
   *
   * @param candidateClass inspected class
   * @param propertyName property name
   * @return {@code true} if matched
   */
  public static boolean matchesTypeSecurityField(
      final Class<?> candidateClass, final String propertyName) {
    if (matchesMultiTenantField(candidateClass.getAnnotation(MultiTenant.class), propertyName)) {
      return true;
    }
    return matchesOwnerField(candidateClass.getAnnotation(EntitySecurity.class), propertyName);
  }

  /** Checks whether {@code propertyName} equals {@link MultiTenant#tenantField()}. */
  public static boolean matchesMultiTenantField(
      final MultiTenant multiTenant, final String propertyName) {
    if (Objects.isNull(multiTenant)) {
      return false;
    }
    return Objects.equals(propertyName, multiTenant.tenantField());
  }

  /** Checks whether {@code propertyName} equals non-blank {@link EntitySecurity#ownerField()}. */
  public static boolean matchesOwnerField(
      final EntitySecurity entitySecurity, final String propertyName) {
    if (Objects.isNull(entitySecurity)) {
      return false;
    }
    final String ownerField = entitySecurity.ownerField();
    if (!EntityAutoValueFormulaUtil.isNotBlankString(ownerField)) {
      return false;
    }
    return Objects.equals(propertyName, ownerField);
  }

  /**
   * Checks whether an entity field carries persistence ID/version or server-computed annotations.
   *
   * @param field declared entity field
   * @return {@code true} when immutable or server-computed
   */
  public static boolean isProtectedAnnotatedField(final Field field) {
    if (field.isAnnotationPresent(Id.class)) {
      return true;
    }
    if (field.isAnnotationPresent(Version.class)) {
      return true;
    }
    if (field.isAnnotationPresent(AutoCode.class)) {
      return true;
    }
    return field.isAnnotationPresent(ComputedField.class);
  }

  /**
   * Detects whether an incoming value equals the implicit Java zero/false default of a primitive
   * field so omitted fields during partial JSON deserialization do not wipe persisted state.
   *
   * @param <V> boxed property value type
   * @param targetClass target entity class
   * @param propertyName property name
   * @param value incoming property value
   * @return {@code true} when target field is primitive and value equals its default zero/false
   */
  public static <V> boolean isPrimitiveDefaultValue(
      final Class<?> targetClass, final String propertyName, final V value) {
    if (Objects.isNull(targetClass)) {
      return false;
    }
    if (Objects.isNull(value)) {
      return false;
    }
    final Field field = PureJavaBeanAccessorUtil.findField(targetClass, propertyName);
    if (Objects.isNull(field)) {
      return false;
    }
    if (!field.getType().isPrimitive()) {
      return false;
    }
    return isBoxedZeroOrFalse(field.getType(), value);
  }

  /**
   * Checks whether a boxed value equals the JVM default value of the given primitive type.
   *
   * @param <V> boxed property value type
   * @param primitiveType primitive field class
   * @param value non-null boxed value
   * @return {@code true} when equal to JVM default zero/false
   */
  public static <V> boolean isBoxedZeroOrFalse(final Class<?> primitiveType, final V value) {
    if (Objects.equals(primitiveType, int.class)) {
      return Objects.equals(value, Integer.valueOf(CommonConstant.ZERO));
    }
    if (Objects.equals(primitiveType, long.class)) {
      return Objects.equals(value, Long.valueOf(CommonConstant.ZERO_LONG));
    }
    if (Objects.equals(primitiveType, boolean.class)) {
      return Objects.equals(value, Boolean.FALSE);
    }
    if (Objects.equals(primitiveType, double.class)) {
      return Objects.equals(value, Double.valueOf(CommonConstant.DOUBLE_ZERO));
    }
    return isSmallPrimitiveZero(primitiveType, value);
  }

  /**
   * Checks smaller primitive types ({@code float}, {@code short}, {@code byte}, {@code char})
   * against JVM zero/null defaults.
   *
   * @param <V> boxed property value type
   * @param primitiveType primitive field class
   * @param value non-null boxed value
   * @return {@code true} when equal to zero or null char
   */
  public static <V> boolean isSmallPrimitiveZero(final Class<?> primitiveType, final V value) {
    if (Objects.equals(primitiveType, float.class)) {
      return Objects.equals(value, Float.valueOf(CommonConstant.FLOAT_ZERO));
    }
    if (Objects.equals(primitiveType, short.class)) {
      return Objects.equals(value, Short.valueOf(CommonConstant.SHORT_ZERO));
    }
    if (Objects.equals(primitiveType, byte.class)) {
      return Objects.equals(value, Byte.valueOf(CommonConstant.BYTE_ZERO));
    }
    if (Objects.equals(primitiveType, char.class)) {
      return Objects.equals(value, Character.valueOf(CommonConstant.CHAR_NULL));
    }
    return false;
  }
}
