package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.core.annotation.HumanPolicy;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.annotation.StateMachine;
import io.github.natswarchuan.core.util.ControllerEndpointTypoValidatorUtil;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.security.util.DatabaseRbacFailFastValidatorUtil;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java Fail-Fast startup validator checking structural consistency of declarative framework
 * annotations ({@link CustomQuery}, {@link MultiTenant}, {@link HumanPolicy}, and {@code
 * ComputedField}) during controller registration before serving HTTP traffic.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class EntityFailFastValidatorUtil {

  private EntityFailFastValidatorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates controller-level declarative annotations such as {@link CustomQuery}.
   *
   * @param controllerInterface dynamic controller interface being registered
   * @throws InvalidConfigurationException when any controller annotation violates invariants
   */
  public static void validateControllerAnnotations(final Class<?> controllerInterface) {
    if (Objects.isNull(controllerInterface)) {
      return;
    }
    ControllerEndpointTypoValidatorUtil.validateEndpointTokens(controllerInterface);
    for (final Method method : controllerInterface.getDeclaredMethods()) {
      validateCustomQueryMethod(controllerInterface, method);
    }
  }

  /**
   * Validates a single controller method annotated with {@link CustomQuery}.
   *
   * @param ownerClass controller interface declaring the method
   * @param method controller method candidate
   * @throws InvalidConfigurationException when SQL value and SQL provider are both absent or broken
   */
  public static void validateCustomQueryMethod(final Class<?> ownerClass, final Method method) {
    if (!method.isAnnotationPresent(CustomQuery.class)) {
      return;
    }
    final CustomQuery customQuery = method.getAnnotation(CustomQuery.class);
    if (!customQuery.value().isBlank()) {
      checkProviderMethodIfPresent(ownerClass, method, customQuery);
      return;
    }
    if (Objects.equals(customQuery.sqlProvider(), Void.class)) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_CUSTOM_QUERY_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_CUSTOM_QUERY_MISSING_SOURCE,
              ownerClass.getSimpleName(),
              method.getName()));
    }
    checkProviderMethodIfPresent(ownerClass, method, customQuery);
  }

  /**
   * Verifies that an explicitly named {@code providerMethod} exists on the SQL provider class.
   *
   * @param ownerClass controller interface declaring {@link CustomQuery}
   * @param method annotated controller method
   * @param customQuery active {@link CustomQuery} metadata
   * @throws InvalidConfigurationException when the declared provider method is missing
   */
  public static void checkProviderMethodIfPresent(
      final Class<?> ownerClass, final Method method, final CustomQuery customQuery) {
    if (Objects.equals(customQuery.sqlProvider(), Void.class)) {
      return;
    }
    if (customQuery.providerMethod().isBlank()) {
      return;
    }
    if (!hasNamedPublicMethod(customQuery.sqlProvider(), customQuery.providerMethod())) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_CUSTOM_QUERY_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_CUSTOM_QUERY_PROVIDER_METHOD_MISSING,
              ownerClass.getSimpleName(),
              method.getName(),
              customQuery.providerMethod(),
              customQuery.sqlProvider().getSimpleName()));
    }
  }

  /**
   * Checks whether a target class exposes a public method matching the specified name.
   *
   * @param targetClass SQL provider class
   * @param methodName method name to search
   * @return {@code true} if at least one public method matches
   */
  public static boolean hasNamedPublicMethod(
      final Class<?> targetClass, final String methodName) {
    for (final Method candidate : targetClass.getMethods()) {
      if (candidate.getName().equals(methodName)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Validates entity-level and field-level declarative annotations ({@link MultiTenant},
   * {@link HumanPolicy}, {@code ComputedField}).
   *
   * @param entityClass JPA entity class registered for an {@code AutoRestController}
   * @throws InvalidConfigurationException when entity annotations reference missing fields or empty rules
   */
  public static void validateEntityAnnotations(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    validateMultiTenantAnnotation(entityClass);
    EntitySecurityFieldFailFastUtil.validateEntitySecurityOwnerField(entityClass);
    EntitySecurityFieldFailFastUtil.validateAutoSlugAndFieldSecurity(entityClass);
    validateHumanPolicyAnnotation(entityClass);
    validateStateMachineAnnotations(entityClass);
    ComputedFieldFailFastUtil.validateComputedFieldsInHierarchy(entityClass);
    DatabaseRbacFailFastValidatorUtil.validateDatabaseRbacAnnotations(entityClass);
  }

  /**
   * Validates {@link StateMachine} transition rule syntax ({@code FROM:TO1,TO2}) on entity fields.
   *
   * @param entityClass JPA entity class to inspect
   * @throws InvalidConfigurationException when any transition rule omits colon or endpoints
   */
  public static void validateStateMachineAnnotations(final Class<?> entityClass) {
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (!field.isAnnotationPresent(StateMachine.class)) {
        continue;
      }
      final StateMachine machine = field.getAnnotation(StateMachine.class);
      for (final String rule : machine.transitions()) {
        if (!EntityStateMachineUtil.isValidTransitionRuleSyntax(rule)) {
          throw new InvalidConfigurationException(
              ErrorConstant.ERR_STATE_MACHINE_CONFIG,
              String.format(
                  ErrorConstant.MSG_STATE_MACHINE_INVALID_RULE,
                  entityClass.getSimpleName(),
                  field.getName(),
                  String.valueOf(rule)));
        }
      }
    }
  }

  /**
   * Validates {@link MultiTenant} tenant field existence on the entity class hierarchy.
   *
   * @param entityClass entity class to inspect
   * @throws InvalidConfigurationException when {@code tenantField} is blank or missing
   */
  public static void validateMultiTenantAnnotation(final Class<?> entityClass) {
    if (!entityClass.isAnnotationPresent(MultiTenant.class)) {
      return;
    }
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (multiTenant.tenantField().isBlank()) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_MULTI_TENANT_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_MULTI_TENANT_BLANK_FIELD,
              entityClass.getSimpleName()));
    }
    if (Objects.isNull(findFieldInHierarchy(entityClass, multiTenant.tenantField()))) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_MULTI_TENANT_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_MULTI_TENANT_FIELD_NOT_FOUND,
              entityClass.getSimpleName(),
              multiTenant.tenantField()));
    }
  }

  /**
   * Validates {@link HumanPolicy} rules and optional {@code stateField} existence.
   *
   * @param entityClass entity class to inspect
   * @throws InvalidConfigurationException when no policy rule is provided or {@code stateField} is missing
   */
  public static void validateHumanPolicyAnnotation(final Class<?> entityClass) {
    if (!entityClass.isAnnotationPresent(HumanPolicy.class)) {
      return;
    }
    final HumanPolicy policy = entityClass.getAnnotation(HumanPolicy.class);
    if (!hasAnyHumanPolicyClause(policy)) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_HUMAN_POLICY_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_HUMAN_POLICY_EMPTY,
              entityClass.getSimpleName()));
    }
    if (policy.stateField().isBlank()) {
      return;
    }
    if (Objects.isNull(findFieldInHierarchy(entityClass, policy.stateField()))) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_HUMAN_POLICY_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_HUMAN_POLICY_STATE_FIELD_MISSING,
              entityClass.getSimpleName(),
              policy.stateField()));
    }
  }

  /**
   * Checks whether at least one of lifecycle, security, or masking rule clauses is non-blank.
   *
   * @param policy active {@link HumanPolicy} instance
   * @return {@code true} if at least one policy section has text
   */
  public static boolean hasAnyHumanPolicyClause(final HumanPolicy policy) {
    if (!policy.lifecycle().isBlank()) {
      return true;
    }
    if (!policy.security().isBlank()) {
      return true;
    }
    return !policy.masking().isBlank();
  }

  /**
   * Finds a declared field anywhere along a class inheritance hierarchy.
   *
   * @param entityClass starting concrete entity class
   * @param fieldName exact Java field name
   * @return resolved {@link Field}, or {@code null} when absent
   */
  public static Field findFieldInHierarchy(
      final Class<?> entityClass, final String fieldName) {
    Class<?> current = entityClass;
    while (Objects.nonNull(current)) {
      try {
        return current.getDeclaredField(fieldName);
      } catch (final NoSuchFieldException ignored) {
        current = current.getSuperclass();
      }
    }
    return null;
  }
}
