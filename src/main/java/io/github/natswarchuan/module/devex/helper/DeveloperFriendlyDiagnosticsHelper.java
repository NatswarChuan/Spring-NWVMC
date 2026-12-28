package io.github.natswarchuan.module.devex.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.EntityFailFastValidatorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.devex.constant.DevExConstant;
import io.github.natswarchuan.module.devex.dto.EntityValidationDiagnosticDto;
import io.github.natswarchuan.module.devex.util.DevExBannerUtil;
import jakarta.persistence.Id;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Developer Experience (DevEx) Helper ensuring zero-friction onboarding for beginners
 * and clear actionable self-diagnostics for enterprise development teams.
 *
 * <p>Prints friendly ASCII welcome banners on startup, introspects entity configurations,
 * and provides clear guidance instead of opaque stacktraces when mistakes happen.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class DeveloperFriendlyDiagnosticsHelper {

  /** Listens for application ready events reflectively and prints welcome banner. */
  public void onApplicationEvent(final Object event) {
    if (Objects.isNull(event)) {
      return;
    }
    try {
      final Method getCtxMethod =
          ReflectionMetadataCacheUtil.resolveMethod(event.getClass(), CommonConstant.STR_GET_APPLICATION_CONTEXT);
      if (Objects.isNull(getCtxMethod)) {
        return;
      }
      final Object context = getCtxMethod.invoke(event);
      if (Objects.isNull(context)) {
        return;
      }
      final Method getEnvMethod =
          ReflectionMetadataCacheUtil.resolveMethod(context.getClass(), CommonConstant.STR_GET_ENVIRONMENT);
      if (Objects.isNull(getEnvMethod)) {
        return;
      }
      final Object environment = getEnvMethod.invoke(context);
      printWelcomeBanner(environment);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_ON_APPLICATION_EVENT_BANNER_REFLECTI, ex.getMessage(), ex);
    }
  }

  /**
   * Prints an encouraging welcome banner and direct URLs gated by runtime availability.
   *
   * @param environment active environment object
   */
  public void printWelcomeBanner(final Object environment) {
    printWelcomeBanner(environment, null);
  }

  /** Prints welcome banner gating Swagger UI and Dev Studio on runtime availability. */
  public void printWelcomeBanner(
      final Object environment, final ControllerToApiProperties properties) {
    DevExBannerUtil.printWelcomeBanner(environment, properties);
  }

  /** Logs Swagger UI URL only when springdoc is detected on the classpath. */
  public void logSwaggerBannerLine(final String port, final String contextPath) {
    DevExBannerUtil.logSwaggerBannerLine(port, contextPath);
  }

  /** Logs Dev Studio URL when enabled, or concise opt-in instructions when disabled. */
  public void logStudioBannerLine(
      final String port, final String contextPath, final ControllerToApiProperties properties) {
    DevExBannerUtil.logStudioBannerLine(port, contextPath, properties);
  }

  /** Resolves the configured HTTP server port or defaults to 8080. */
  public String resolveServerPort(final Object environment) {
    return DevExBannerUtil.resolveServerPort(environment);
  }

  /** Resolves the configured servlet context path or defaults to empty string. */
  public String resolveContextPath(final Object environment) {
    return DevExBannerUtil.resolveContextPath(environment);
  }

  /**
   * Validates an entity class for common beginner omissions (@Id, no-arg constructor).
   *
   * @param entityClass candidate entity class
   * @return diagnostic evaluation DTO
   */
  public EntityValidationDiagnosticDto validateEntityClass(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return EntityValidationDiagnosticDto.builder()
          .entityName(CommonConstant.EMPTY_STRING)
          .fullyCompliant(false)
          .recommendedFix(CommonConstant.STR_ENTITY_CLASS_CANNOT_BE_NULL)
          .build();
    }
    final String name = entityClass.getSimpleName();
    final Field idField = findIdField(entityClass);
    final boolean hasDefaultCtor = hasNoArgConstructor(entityClass);
    final EntityValidationDiagnosticDto structuralIssue =
        diagnoseStructuralIssue(entityClass, idField, hasDefaultCtor);
    if (Objects.nonNull(structuralIssue)) {
      return structuralIssue;
    }
    return diagnoseAnnotationsAndBuildSuccess(entityClass, name, idField);
  }

  /** Checks {@code @Id}, no-arg constructor, and UUID {@code id} field invariants. */
  public EntityValidationDiagnosticDto diagnoseStructuralIssue(
      final Class<?> entityClass, final Field idField, final boolean hasDefaultCtor) {
    final String name = entityClass.getSimpleName();
    if (Objects.isNull(idField)) {
      log.warn(DevExConstant.MSG_MISSING_ID_FIX, name);
      return EntityValidationDiagnosticDto.builder()
          .entityName(name).hasIdAnnotation(false).hasDefaultConstructor(hasDefaultCtor)
          .fullyCompliant(false)
          .recommendedFix(formatDiagnosticFix(DevExConstant.MSG_MISSING_ID_FIX, name)).build();
    }
    if (!hasDefaultCtor) {
      log.warn(DevExConstant.MSG_MISSING_CONSTRUCTOR_FIX, name);
      return EntityValidationDiagnosticDto.builder()
          .entityName(name).hasIdAnnotation(true).hasDefaultConstructor(false)
          .primaryKeyFieldName(idField.getName()).fullyCompliant(false)
          .recommendedFix(formatDiagnosticFix(DevExConstant.MSG_MISSING_CONSTRUCTOR_FIX, name)).build();
    }
    if (!hasUuidPrimaryKeyNamedId(idField)) {
      return EntityValidationDiagnosticDto.builder()
          .entityName(name).hasIdAnnotation(true).hasDefaultConstructor(true)
          .primaryKeyFieldName(idField.getName()).fullyCompliant(false)
          .recommendedFix(String.format(ErrorConstant.MSG_ENTITY_PRIMARY_KEY_TYPE, name)).build();
    }
    return null;
  }

  /** Validates declarative entity annotations and returns the final diagnostic DTO. */
  public EntityValidationDiagnosticDto diagnoseAnnotationsAndBuildSuccess(
      final Class<?> entityClass, final String name, final Field idField) {
    if (!BaseAuditEntity.class.isAssignableFrom(entityClass)) {
      log.warn(ErrorConstant.MSG_ENTITY_NON_AUDIT_WARN, name);
    }
    try {
      EntityFailFastValidatorUtil.validateEntityAnnotations(entityClass);
    } catch (final InvalidConfigurationException ex) {
      return EntityValidationDiagnosticDto.builder()
          .entityName(name).hasIdAnnotation(true).hasDefaultConstructor(true)
          .primaryKeyFieldName(idField.getName()).fullyCompliant(false)
          .recommendedFix(ex.getMessage()).build();
    }
    log.debug(DevExConstant.MSG_ENTITY_VALID, name, idField.getName());
    return EntityValidationDiagnosticDto.builder()
        .entityName(name).hasIdAnnotation(true).hasDefaultConstructor(true)
        .primaryKeyFieldName(idField.getName()).fullyCompliant(true).build();
  }

  /**
   * Checks whether an entity {@code @Id} field is named {@code id} and typed as {@link UUID}.
   *
   * @param idField annotated primary key field
   * @return {@code true} when compliant with dynamic UUIDv7 CRUD routing
   */
  public boolean hasUuidPrimaryKeyNamedId(final Field idField) {
    if (!Objects.equals(idField.getName(), CommonConstant.FIELD_ID)) {
      return false;
    }
    return UUID.class.equals(idField.getType());
  }

  /**
   * Locates the field annotated with @Id in the class hierarchy.
   *
   * @param entityClass target entity class
   * @return Id field or null
   */
  public Field findIdField(final Class<?> entityClass) {
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (field.isAnnotationPresent(Id.class)) {
        return field;
      }
    }
    return null;
  }

  /**
   * Checks if class declares a public or protected zero-argument constructor.
   *
   * @param entityClass target entity class
   * @return true if default constructor exists
   */
  public boolean hasNoArgConstructor(final Class<?> entityClass) {
    for (final Constructor<?> ctor : entityClass.getDeclaredConstructors()) {
      if (ctor.getParameterCount() == CommonConstant.ZERO) {
        return true;
      }
    }
    return false;
  }

  /**
   * Formats a diagnostic template by substituting the SLF4J {@code {}} placeholder with the
   * inspected entity simple name.
   *
   * @param template diagnostic template containing {@code {}}
   * @param entityName target entity simple class name
   * @return human-readable formatted fix suggestion without raw placeholders
   */
  public String formatDiagnosticFix(final String template, final String entityName) {
    if (Objects.isNull(template)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (Objects.isNull(entityName)) {
      return template;
    }
    return template.replace(CommonConstant.PLACEHOLDER_BRACES, entityName);
  }
}

