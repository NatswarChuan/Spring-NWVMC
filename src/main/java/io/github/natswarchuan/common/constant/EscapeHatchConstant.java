package io.github.natswarchuan.common.constant;

/**
 * Constants for Escape Hatch {@code @ServiceOverride} routing, bridged {@code default} method
 * dispatch, and standard Spring Boot Code Ejection templates.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class EscapeHatchConstant {

  private EscapeHatchConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Developer-only REST endpoint ejecting any @AutoRestController into standard Spring files. */
  public static final String PATH_STUDIO_EJECT = "/system/studio/eject";

  /** Bean name suffix used when discovering conventional controller service overrides. */
  public static final String SUFFIX_SERVICE_OVERRIDE_BEAN = "ServiceOverride";

  /** Package suffix appended when synthesizing ejected controller sources. */
  public static final String PKG_SUFFIX_CONTROLLER = ".ejected.controller";

  /** Package suffix appended when synthesizing ejected service contract sources. */
  public static final String PKG_SUFFIX_SERVICE = ".ejected.service";

  /** Package suffix appended when synthesizing ejected service implementation sources. */
  public static final String PKG_SUFFIX_SERVICE_IMPL = ".ejected.service.impl";

  /** Package suffix appended when synthesizing ejected repository sources. */
  public static final String PKG_SUFFIX_REPOSITORY = ".ejected.repository";

  /** Package suffix appended when synthesizing ejected DTO sources. */
  public static final String PKG_SUFFIX_DTO = ".ejected.dto";

  /** Default fallback base package when an entity belongs to the default package. */
  public static final String DEFAULT_EJECT_BASE_PACKAGE = "com.example.api";

  /** Generated filename suffix for ejected REST controller classes. */
  public static final String SUFFIX_EJECTED_CONTROLLER_FILE = "EjectedController.java";

  /** Generated filename suffix for ejected Service interfaces. */
  public static final String SUFFIX_EJECTED_SERVICE_FILE = "EjectedService.java";

  /** Generated filename suffix for ejected ServiceImpl classes. */
  public static final String SUFFIX_EJECTED_SERVICE_IMPL_FILE = "EjectedServiceImpl.java";

  /** Generated filename suffix for ejected Spring Data JPA repositories. */
  public static final String SUFFIX_EJECTED_REPOSITORY_FILE = "EjectedRepository.java";

  /** Generated filename suffix for ejected DTO classes. */
  public static final String SUFFIX_EJECTED_DTO_FILE = "EjectedDto.java";

  /** Error code thrown when a declared @ServiceOverride target bean cannot be resolved. */
  public static final String ERR_SERVICE_OVERRIDE_BEAN_MISSING =
      "error.escape_hatch.bean_not_found";

  /** Error message format when @ServiceOverride bean resolution fails. */
  public static final String MSG_SERVICE_OVERRIDE_BEAN_MISSING =
      "Configured @ServiceOverride target bean not found for controller method [%s.%s]";

  /** Error code thrown when a declared @ServiceOverride target method signature cannot be resolved. */
  public static final String ERR_SERVICE_OVERRIDE_METHOD_MISSING =
      "error.escape_hatch.method_not_found";

  /** Error message format when @ServiceOverride method resolution fails. */
  public static final String MSG_SERVICE_OVERRIDE_METHOD_MISSING =
      "Target override method [%s] with compatible parameter types (arity=%d) not found on bean [%s]";

  /** Error code thrown when Code Ejection receives a blank or unknown controller/entity target. */
  public static final String ERR_EJECT_CONTROLLER_REQUIRED = "error.studio.eject.target_required";

  /** Error message when Code Ejection target entity or controller is invalid. */
  public static final String MSG_EJECT_CONTROLLER_REQUIRED =
      "Target controller or entity name could not be resolved for code ejection: %s";

  /** Error code thrown when Code Ejection cannot locate a registered entity matching target. */
  public static final String ERR_EJECT_ENTITY_NOT_FOUND = "error.studio.eject.target_not_found";

  /** Error message when Code Ejection finds no entity matching the requested target name. */
  public static final String MSG_EJECT_ENTITY_NOT_FOUND =
      "No registered @AutoRestController entity found for code ejection target: %s";

  /** Java numeric literal suffix emitted for {@code Long} annotation attributes. */
  public static final String LITERAL_SUFFIX_LONG = "L";

  /** Java numeric literal suffix emitted for finite {@code Float} annotation attributes. */
  public static final String LITERAL_SUFFIX_FLOAT = "F";

  /** Java numeric literal suffix emitted for finite {@code Double} annotation attributes. */
  public static final String LITERAL_SUFFIX_DOUBLE = "D";

  /** Log message emitted when starting Escape Hatch evaluation. */
  public static final String LOG_START_ESCAPE_HATCH =
      "Evaluating Escape Hatch dispatch for controller={}#{}";

  /** Log message emitted when invoking a controller interface default override. */
  public static final String LOG_DEFAULT_OVERRIDE_INVOKED =
      "Finished Escape Hatch invocation via interface default method {}#{}";

  /** Log message emitted when invoking a @ServiceOverride custom Spring bean method. */
  public static final String LOG_SERVICE_OVERRIDE_INVOKED =
      "Finished Escape Hatch invocation via @ServiceOverride bean={}#{}";

  /** Log message emitted when starting code ejection. */
  public static final String LOG_START_EJECT = "Starting standard Spring code ejection for target={}";

  /** Log message emitted when finishing code ejection. */
  public static final String LOG_FINISH_EJECT =
      "Finished standard Spring code ejection for entity={}, files={}";

  /** OpenAPI operation summary for Code Ejection endpoint. */
  public static final String SWAGGER_SUMMARY_EJECT =
      "Eject @AutoRestController into standard Spring Boot REST/Service/Repository source files";

  /** OpenAPI operation description for Code Ejection endpoint. */
  public static final String SWAGGER_DESC_EJECT =
      "Generates standalone, dependency-free Controller, Service, ServiceImpl, JpaRepository, and DTO source code for zero lock-in migration.";

  /** OpenAPI parameter name for controller or entity lookup during code ejection. */
  public static final String PARAM_CONTROLLER_NAME = "target";

  /** OpenAPI parameter description for code ejection target lookup. */
  public static final String PARAM_CONTROLLER_DESC =
      "Entity simple name or @AutoRestController interface simple name (e.g., Product)";

  /** Schema description for EjectedCodeBundleDto. */
  public static final String SCHEMA_BUNDLE_DESC =
      "Bundle of standalone standard Spring Boot Java source files ejected from an @AutoRestController";

  /** Schema description for ejected entityName field. */
  public static final String SCHEMA_ENTITY_NAME_DESC = "Target JPA entity simple name";

  /** Schema description for ejected basePath field. */
  public static final String SCHEMA_BASE_PATH_DESC = "Resolved REST API base URI path";

  /** Schema description for ejected packageName field. */
  public static final String SCHEMA_PACKAGE_NAME_DESC = "Root Java package of generated artifacts";

  /** OpenAPI schema example base URI path for ejected controllers. */
  public static final String EXAMPLE_BASE_PATH = "/api/v1/products";

  /** OpenAPI schema example package name for ejected artifacts. */
  public static final String EXAMPLE_PACKAGE_NAME = "com.example.api";

  /** OpenAPI tag name for Developer Live Studio &amp; Code Ejection endpoints. */
  public static final String SWAGGER_TAG_STUDIO = "Developer Studio & Ejection";

  /** OpenAPI tag description for Developer Live Studio endpoints. */
  public static final String SWAGGER_TAG_DESC_STUDIO =
      "Development-only introspection and standard Spring Boot code ejection endpoints";

  /** Schema description for generatedFiles map field. */
  public static final String SCHEMA_FILES_MAP_DESC =
      "Ordered map of generated Java filenames to formatted source code";

  /** Schema description for optional post-ejection migration checklist markdown. */
  public static final String SCHEMA_MIGRATION_CHECKLIST_DESC =
      "Post-ejection security, validation, and operational migration checklist in Markdown format";

  /** OpenAPI example value for ejected entity name. */
  public static final String EXAMPLE_ENTITY_NAME = "Product";
}
