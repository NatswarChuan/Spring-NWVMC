package io.github.natswarchuan.module.studio.dto;

import java.lang.reflect.Field;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying template rendering context for ejected Spring Boot source generation.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class EjectionTemplateContextDto {

  /** Root Java package for generated artifacts. */
  private final String basePackage;

  /** Declaring Java package of the source entity. */
  private final String entityPackage;

  /** Target entity class descriptor. */
  private final Class<?> entityClass;

  /** Simple class name of the target entity. */
  private final String entityName;

  /** Normalized REST API base path. */
  private final String basePath;

  /** Optional import line for non-{@code java.lang} primary key types. */
  private final String idImportLine;

  /** Simple name of the entity primary key type. */
  private final String idTypeName;

  /** Reflected entity field list used for DTO and mapper generation. */
  private final List<Field> fields;
}
