package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EscapeHatchConstant;
import io.github.natswarchuan.common.constant.EscapeHatchTemplateConstant;
import io.github.natswarchuan.common.util.LambdaAccessorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.studio.dto.EjectedCodeBundleDto;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure static Code Ejection engine generating standalone, enterprise-compliant Spring Boot 3
 * Controller, Service, ServiceImpl, Repository, and DTO Java files from any
 * {@code @AutoRestController} entity graph.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class ControllerEjectionGeneratorUtil {

  private ControllerEjectionGeneratorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Generates a complete bundle of standalone Spring Boot Java files for the given entity and URI
   * base path.
   *
   * @param entityClass target JPA entity class
   * @param basePath normalized API base path
   * @param basePackage root Java package for generated artifacts
   * @return {@link EjectedCodeBundleDto} holding generated files keyed by filename
   */
  public static EjectedCodeBundleDto generateEjectedBundle(
      final Class<?> entityClass, final String basePath, final String basePackage) {
    final String safePackage = resolveBasePackage(entityClass, basePackage);
    final String entityName = entityClass.getSimpleName();
    final String entityPkg = resolveEntityPackage(entityClass);
    final String controllerPkg = safePackage + EscapeHatchConstant.PKG_SUFFIX_CONTROLLER;
    final String servicePkg = safePackage + EscapeHatchConstant.PKG_SUFFIX_SERVICE;
    final String serviceImplPkg = safePackage + EscapeHatchConstant.PKG_SUFFIX_SERVICE_IMPL;
    final String repositoryPkg = safePackage + EscapeHatchConstant.PKG_SUFFIX_REPOSITORY;
    final String dtoPkg = safePackage + EscapeHatchConstant.PKG_SUFFIX_DTO;

    final Map<String, String> files = new LinkedHashMap<>();
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_DTO_FILE,
        buildDtoSource(entityClass, dtoPkg, entityPkg));
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_REPOSITORY_FILE,
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_REPOSITORY, repositoryPkg, entityPkg, entityName));
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_FILE,
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_SERVICE, servicePkg, dtoPkg, entityName));
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_IMPL_FILE,
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_SERVICE_IMPL,
            serviceImplPkg,
            dtoPkg,
            entityName,
            entityPkg,
            repositoryPkg,
            servicePkg));
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_CONTROLLER_FILE,
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_CONTROLLER,
            controllerPkg,
            dtoPkg,
            entityName,
            servicePkg,
            basePath));

    return EjectedCodeBundleDto.builder()
        .entityName(entityName)
        .basePath(basePath)
        .packageName(safePackage)
        .generatedFiles(files)
        .build();
  }

  /**
   * Builds standalone DTO source code complete with Builder-based {@code fromEntity} and {@code
   * toEntity} conversions.
   *
   * @param entityClass target entity class
   * @param dtoPkg destination package for generated DTO
   * @param entityPkg package declaring entity class
   * @return formatted Java source string
   */
  public static String buildDtoSource(
      final Class<?> entityClass, final String dtoPkg, final String entityPkg) {
    final String entityName = entityClass.getSimpleName();
    final StringBuilder sb = new StringBuilder();
    sb.append(
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_DTO_HEADER, dtoPkg, entityPkg, entityName));
    final java.util.List<Field> fields =
        ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass);
    appendDtoFields(sb, fields);
    appendFromEntityMapper(sb, entityName, fields);
    appendToEntityMapper(sb, entityName, fields);
    sb.append(EscapeHatchTemplateConstant.TEMPLATE_DTO_FOOTER);
    return sb.toString();
  }

  /**
   * Appends eligible entity fields to generated DTO body.
   *
   * @param sb target buffer
   * @param fields entity hierarchy fields
   */
  public static void appendDtoFields(final StringBuilder sb, final java.util.List<Field> fields) {
    for (final Field field : fields) {
      if (isEligibleDtoField(field)) {
        sb.append(
            String.format(
                EscapeHatchTemplateConstant.TEMPLATE_DTO_FIELD,
                field.getType().getCanonicalName(),
                field.getName()));
      }
    }
  }

  /**
   * Appends Builder-based {@code fromEntity} mapper lines.
   *
   * @param sb target buffer
   * @param entityName entity simple name
   * @param fields entity hierarchy fields
   */
  public static void appendFromEntityMapper(
      final StringBuilder sb, final String entityName, final java.util.List<Field> fields) {
    sb.append(String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_MAPPERS_HEADER, entityName));
    for (final Field field : fields) {
      if (isEligibleDtoField(field)) {
        sb.append(
            String.format(
                EscapeHatchTemplateConstant.TEMPLATE_DTO_FROM_LINE,
                field.getName(),
                LambdaAccessorUtil.capitalizePropertyName(field.getName())));
      }
    }
  }

  /**
   * Appends Builder-based {@code toEntity} mapper lines.
   *
   * @param sb target buffer
   * @param entityName entity simple name
   * @param fields entity hierarchy fields
   */
  public static void appendToEntityMapper(
      final StringBuilder sb, final String entityName, final java.util.List<Field> fields) {
    sb.append(String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_HEADER, entityName));
    for (final Field field : fields) {
      if (isEligibleDtoField(field)) {
        sb.append(
            String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_LINE, field.getName()));
      }
    }
  }

  /**
   * Checks whether field should appear inside generated DTO source code.
   *
   * @param field candidate entity field
   * @return {@code true} if non-static and non-synthetic
   */
  public static boolean isEligibleDtoField(final Field field) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    if (field.getName().startsWith(EscapeHatchTemplateConstant.PREFIX_DOLLAR_SYNTHETIC)) {
      return false;
    }
    return !Objects.equals(field.getName(), EscapeHatchTemplateConstant.FIELD_SERIAL_VERSION_UID);
  }

  /**
   * Resolves root base package for generated artifacts.
   *
   * @param entityClass entity class
   * @param explicitBasePackage optional caller-provided base package
   * @return resolved non-blank Java base package
   */
  public static String resolveBasePackage(
      final Class<?> entityClass, final String explicitBasePackage) {
    if (Objects.isNull(explicitBasePackage)) {
      return resolveEntityPackage(entityClass);
    }
    if (explicitBasePackage.isBlank()) {
      return resolveEntityPackage(entityClass);
    }
    return explicitBasePackage.trim();
  }

  /**
   * Resolves declaring package of an entity class with safe fallback.
   *
   * @param entityClass target entity class
   * @return declaring package name
   */
  public static String resolveEntityPackage(final Class<?> entityClass) {
    if (Objects.isNull(entityClass.getPackage())) {
      return EscapeHatchConstant.DEFAULT_EJECT_BASE_PACKAGE;
    }
    return entityClass.getPackage().getName();
  }
}
