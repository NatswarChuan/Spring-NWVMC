package io.github.natswarchuan.module.devex.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.common.util.EntityFailFastValidatorUtil;
import io.github.natswarchuan.common.util.FrameworkVersionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.devex.constant.DevExConstant;
import io.github.natswarchuan.module.devex.dto.EntityValidationDiagnosticDto;
import jakarta.persistence.Id;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;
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

  /**
   * Listens for application ready events reflectively and prints welcome banner.
   *
   * @param event application event instance
   */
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
   * Prints an encouraging welcome banner and direct URLs to Swagger and Telemetry.
   *
   * @param environment active environment object
   */
  public void printWelcomeBanner(final Object environment) {
    final String port = resolveServerPort(environment);
    final String contextPath = resolveContextPath(environment);

    log.info(DevExConstant.BANNER_LINE);
    log.info(
        DevExConstant.BANNER_TITLE_PREFIX
            + FrameworkVersionUtil.resolveVersion()
            + DevExConstant.BANNER_TITLE_SUFFIX);
    log.info(DevExConstant.BANNER_DOCS, port, contextPath);
    log.info(DevExConstant.BANNER_STUDIO, port, contextPath);
    log.info(DevExConstant.BANNER_TELEMETRY, port, contextPath);
    log.info(DevExConstant.BANNER_SUMMARY);
    log.info(DevExConstant.BANNER_TIP);
    log.info(DevExConstant.BANNER_LINE);
  }

  /**
   * Resolves the configured HTTP server port or defaults to 8080.
   *
   * @param environment environment object
   * @return server port string
   */
  public String resolveServerPort(final Object environment) {
    if (Objects.isNull(environment)) {
      return DevExConstant.DEFAULT_SERVER_PORT;
    }
    try {
      final Method getPropMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              environment.getClass(), CommonConstant.STR_GET_PROPERTY, String.class);
      if (Objects.isNull(getPropMethod)) {
        return DevExConstant.DEFAULT_SERVER_PORT;
      }
      final Object portObj = getPropMethod.invoke(environment, DevExConstant.PROP_SERVER_PORT);
      if (Objects.isNull(portObj)) {
        return DevExConstant.DEFAULT_SERVER_PORT;
      }
      final String trimmed = portObj.toString().trim();
      if (!trimmed.isEmpty()) {
        return trimmed;
      }
    } catch (final Exception ignored) {
      // Ignored - fallback to default port
    }
    return DevExConstant.DEFAULT_SERVER_PORT;
  }

  /**
   * Resolves the configured servlet context path or defaults to empty string.
   *
   * @param environment environment object
   * @return context path string
   */
  public String resolveContextPath(final Object environment) {
    if (Objects.isNull(environment)) {
      return CommonConstant.EMPTY_STRING;
    }
    try {
      final Method getPropMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              environment.getClass(), CommonConstant.STR_GET_PROPERTY, String.class);
      if (Objects.isNull(getPropMethod)) {
        return CommonConstant.EMPTY_STRING;
      }
      final Object ctxObj = getPropMethod.invoke(environment, DevExConstant.PROP_CONTEXT_PATH);
      if (Objects.nonNull(ctxObj)) {
        return ctxObj.toString().trim();
      }
    } catch (final Exception ignored) {
      // Ignored - fallback to empty string
    }
    return CommonConstant.EMPTY_STRING;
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
    final boolean hasId = Objects.nonNull(idField);
    final boolean hasDefaultCtor = hasNoArgConstructor(entityClass);

    if (!hasId) {
      log.warn(DevExConstant.MSG_MISSING_ID_FIX, name);
      return EntityValidationDiagnosticDto.builder()
          .entityName(name)
          .hasIdAnnotation(false)
          .hasDefaultConstructor(hasDefaultCtor)
          .fullyCompliant(false)
          .recommendedFix(formatDiagnosticFix(DevExConstant.MSG_MISSING_ID_FIX, name))
          .build();
    }

    if (!hasDefaultCtor) {
      log.warn(DevExConstant.MSG_MISSING_CONSTRUCTOR_FIX, name);
      return EntityValidationDiagnosticDto.builder()
          .entityName(name)
          .hasIdAnnotation(true)
          .hasDefaultConstructor(false)
          .primaryKeyFieldName(idField.getName())
          .fullyCompliant(false)
          .recommendedFix(formatDiagnosticFix(DevExConstant.MSG_MISSING_CONSTRUCTOR_FIX, name))
          .build();
    }

    try {
      EntityFailFastValidatorUtil.validateEntityAnnotations(entityClass);
    } catch (final InvalidConfigurationException ex) {
      return EntityValidationDiagnosticDto.builder()
          .entityName(name)
          .hasIdAnnotation(true)
          .hasDefaultConstructor(true)
          .primaryKeyFieldName(idField.getName())
          .fullyCompliant(false)
          .recommendedFix(ex.getMessage())
          .build();
    }

    log.debug(DevExConstant.MSG_ENTITY_VALID, name, idField.getName());
    return EntityValidationDiagnosticDto.builder()
        .entityName(name)
        .hasIdAnnotation(true)
        .hasDefaultConstructor(true)
        .primaryKeyFieldName(idField.getName())
        .fullyCompliant(true)
        .build();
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

