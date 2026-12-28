package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EscapeHatchConstant;
import io.github.natswarchuan.common.constant.EscapeHatchTemplateConstant;
import io.github.natswarchuan.module.studio.dto.EjectedCodeBundleDto;
import io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto;
import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure static Code Ejection orchestrator synthesizing standalone, compilable Spring Boot 3
 * Controller, Service, ServiceImpl, Repository, and DTO Java files from any
 * {@code @AutoRestController} entity graph.
 *
 * @author NatswarChuan
 * @version 0.1.1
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
    final Map<String, String> files = buildEjectedFilesMap(entityClass, basePath, safePackage);
    final String checklist =
        String.format(EscapeHatchTemplateConstant.TEMPLATE_MIGRATION_CHECKLIST, entityName, basePath);
    return EjectedCodeBundleDto.builder()
        .entityName(entityName)
        .basePath(basePath)
        .packageName(safePackage)
        .generatedFiles(files)
        .migrationChecklist(checklist)
        .build();
  }

  /** Synthesizes the standalone DTO, Repository, Service, ServiceImpl, and Controller source map. */
  public static Map<String, String> buildEjectedFilesMap(
      final Class<?> entityClass, final String basePath, final String safePackage) {
    final String entityName = entityClass.getSimpleName();
    final String entityPkg = resolveEntityPackage(entityClass);
    final Class<?> idType = resolveEntityIdType(entityClass);
    final EjectionTemplateContextDto templateCtx =
        EjectionTemplateContextDto.builder()
            .basePackage(safePackage)
            .entityPackage(entityPkg)
            .entityName(entityName)
            .basePath(basePath)
            .idImportLine(formatIdImportLine(idType))
            .idTypeName(idType.getSimpleName())
            .build();
    final Map<String, String> files = new LinkedHashMap<>();
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_DTO_FILE,
        buildDtoSource(entityClass, safePackage + EscapeHatchConstant.PKG_SUFFIX_DTO, entityPkg));
    putRepositoryAndServiceSources(files, templateCtx);
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_IMPL_FILE,
        formatServiceImplSource(templateCtx));
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_CONTROLLER_FILE,
        formatControllerSource(templateCtx));
    return files;
  }

  /** Populates generated Repository and Service interface source entries into {@code files}. */
  public static void putRepositoryAndServiceSources(
      final Map<String, String> files, final EjectionTemplateContextDto ctx) {
    final String entityName = ctx.getEntityName();
    final String basePkg = ctx.getBasePackage();
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_REPOSITORY_FILE,
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_REPOSITORY,
            basePkg + EscapeHatchConstant.PKG_SUFFIX_REPOSITORY,
            ctx.getEntityPackage(),
            entityName,
            ctx.getIdImportLine(),
            ctx.getIdTypeName()));
    files.put(
        entityName + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_FILE,
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_SERVICE,
            basePkg + EscapeHatchConstant.PKG_SUFFIX_SERVICE,
            basePkg + EscapeHatchConstant.PKG_SUFFIX_DTO,
            entityName,
            ctx.getIdImportLine(),
            ctx.getIdTypeName()));
  }

  /** Resolves the declared {@code @Id} field type, falling back to {@link java.util.UUID}. */
  public static Class<?> resolveEntityIdType(final Class<?> entityClass) {
    for (final Field field :
        io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveAllHierarchyFields(
            entityClass)) {
      if (field.isAnnotationPresent(jakarta.persistence.Id.class)) {
        return field.getType();
      }
    }
    return java.util.UUID.class;
  }

  /** Formats an import statement for {@code idType} when outside {@code java.lang}. */
  public static String formatIdImportLine(final Class<?> idType) {
    if (Objects.isNull(idType)) {
      return EscapeHatchTemplateConstant.DEFAULT_ID_IMPORT_LINE;
    }
    final String fqcn = idType.getCanonicalName();
    if (Objects.isNull(fqcn)) {
      return EscapeHatchTemplateConstant.DEFAULT_ID_IMPORT_LINE;
    }
    if (fqcn.startsWith(EscapeHatchTemplateConstant.PREFIX_JAVA_LANG)) {
      return CommonConstant.EMPTY_STRING;
    }
    return String.format(EscapeHatchTemplateConstant.TEMPLATE_IMPORT_LINE, fqcn);
  }

  /**
   * Formats ejected transactional Spring {@code @Service} implementation source code.
   *
   * @param basePkg root Java package
   * @param entityPkg declaring entity package
   * @param entityName entity simple class name
   * @return formatted service implementation source code
   */
  public static String formatServiceImplSource(
      final String basePkg, final String entityPkg, final String entityName) {
    return formatServiceImplSource(
        EjectionTemplateContextDto.builder()
            .basePackage(basePkg)
            .entityPackage(entityPkg)
            .entityName(entityName)
            .idImportLine(EscapeHatchTemplateConstant.DEFAULT_ID_IMPORT_LINE)
            .idTypeName(EscapeHatchTemplateConstant.DEFAULT_ID_TYPE_NAME)
            .build());
  }

  /** Formats ejected {@code @Service} implementation with dynamic primary key type. */
  public static String formatServiceImplSource(final EjectionTemplateContextDto ctx) {
    return String.format(
        EscapeHatchTemplateConstant.TEMPLATE_SERVICE_IMPL,
        ctx.getBasePackage() + EscapeHatchConstant.PKG_SUFFIX_SERVICE_IMPL,
        ctx.getBasePackage() + EscapeHatchConstant.PKG_SUFFIX_DTO,
        ctx.getEntityName(),
        ctx.getEntityPackage(),
        ctx.getBasePackage() + EscapeHatchConstant.PKG_SUFFIX_REPOSITORY,
        ctx.getBasePackage() + EscapeHatchConstant.PKG_SUFFIX_SERVICE,
        ctx.getIdImportLine(),
        ctx.getIdTypeName());
  }

  /**
   * Formats ejected {@code @RestController} source code.
   *
   * @param basePkg root Java package
   * @param entityName entity simple class name
   * @param basePath normalized REST endpoint URI base path
   * @return formatted controller source code
   */
  public static String formatControllerSource(
      final String basePkg, final String entityName, final String basePath) {
    return formatControllerSource(
        EjectionTemplateContextDto.builder()
            .basePackage(basePkg)
            .entityName(entityName)
            .basePath(basePath)
            .idImportLine(EscapeHatchTemplateConstant.DEFAULT_ID_IMPORT_LINE)
            .idTypeName(EscapeHatchTemplateConstant.DEFAULT_ID_TYPE_NAME)
            .build());
  }

  /** Formats ejected {@code @RestController} source code with dynamic primary key type. */
  public static String formatControllerSource(final EjectionTemplateContextDto ctx) {
    return String.format(
        EscapeHatchTemplateConstant.TEMPLATE_CONTROLLER,
        ctx.getBasePackage() + EscapeHatchConstant.PKG_SUFFIX_CONTROLLER,
        ctx.getBasePackage() + EscapeHatchConstant.PKG_SUFFIX_DTO,
        ctx.getEntityName(),
        ctx.getBasePackage() + EscapeHatchConstant.PKG_SUFFIX_SERVICE,
        ctx.getBasePath(),
        ctx.getIdImportLine(),
        ctx.getIdTypeName());
  }

  /**
   * Delegates DTO source generation to {@link ControllerEjectionDtoUtil}.
   *
   * @param entityClass target entity class
   * @param dtoPkg destination package for generated DTO
   * @param entityPkg package declaring entity class
   * @return formatted Java source string
   */
  public static String buildDtoSource(
      final Class<?> entityClass, final String dtoPkg, final String entityPkg) {
    return ControllerEjectionDtoUtil.buildDtoSource(entityClass, dtoPkg, entityPkg);
  }

  /**
   * Checks whether field should appear inside generated DTO source code.
   *
   * @param field candidate entity field
   * @return {@code true} if non-static and non-synthetic
   */
  public static boolean isEligibleDtoField(final Field field) {
    return ControllerEjectionDtoUtil.isEligibleDtoField(field);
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
