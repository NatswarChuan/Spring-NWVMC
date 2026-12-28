package io.github.natswarchuan.common.constant;

/**
 * Pure source-generation templates used by {@code ControllerEjectionGeneratorUtil} to synthesize
 * standalone, zero-lock-in Spring Boot 3 Controller, Service, ServiceImpl, Repository, and DTO
 * files.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-15
 */
public final class EscapeHatchTemplateConstant {

  private EscapeHatchTemplateConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Package prefix for standard entity model imports inside generated artifacts. */
  public static final String HEADER_PACKAGE = "package %s;\n\n";

  /** Format template generating a standalone Spring Boot @RestController coordinator. */
  public static final String TEMPLATE_CONTROLLER =
      "package %1$s;\n\n"
          + "import %2$s.%3$sEjectedDto;\n"
          + "import %4$s.%3$sEjectedService;\n"
          + "import io.swagger.v3.oas.annotations.Operation;\n"
          + "import io.swagger.v3.oas.annotations.tags.Tag;\n"
          + "import jakarta.validation.Valid;\n"
          + "import java.util.List;\n"
          + "%6$s"
          + "import lombok.RequiredArgsConstructor;\n"
          + "import org.springframework.http.HttpStatus;\n"
          + "import org.springframework.http.ResponseEntity;\n"
          + "import org.springframework.web.bind.annotation.DeleteMapping;\n"
          + "import org.springframework.web.bind.annotation.GetMapping;\n"
          + "import org.springframework.web.bind.annotation.PathVariable;\n"
          + "import org.springframework.web.bind.annotation.PostMapping;\n"
          + "import org.springframework.web.bind.annotation.PutMapping;\n"
          + "import org.springframework.web.bind.annotation.RequestBody;\n"
          + "import org.springframework.web.bind.annotation.RequestMapping;\n"
          + "import org.springframework.web.bind.annotation.RestController;\n\n"
          + "/** Ejected standalone REST controller for %3$s. */\n"
          + "@RestController\n"
          + "@RequestMapping(\"%5$s\")\n"
          + "@RequiredArgsConstructor\n"
          + "@Tag(name = \"%3$s API\")\n"
          + "public class %3$sEjectedController {\n\n"
          + "  private final %3$sEjectedService service;\n\n"
          + "  @GetMapping\n"
          + "  @Operation(summary = \"List all %3$s records\")\n"
          + "  public ResponseEntity<List<%3$sEjectedDto>> findAll() {\n"
          + "    return ResponseEntity.ok(service.findAll());\n"
          + "  }\n\n"
          + "  @GetMapping(\"/{id}\")\n"
          + "  @Operation(summary = \"Find %3$s by ID\")\n"
          + "  public ResponseEntity<%3$sEjectedDto> findById(@PathVariable final %7$s id) {\n"
          + "    return ResponseEntity.ok(service.findById(id));\n"
          + "  }\n\n"
          + "  @PostMapping\n"
          + "  @Operation(summary = \"Create a new %3$s\")\n"
          + "  public ResponseEntity<%3$sEjectedDto> create(@Valid @RequestBody final %3$sEjectedDto request) {\n"
          + "    return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));\n"
          + "  }\n\n"
          + "  @PutMapping(\"/{id}\")\n"
          + "  @Operation(summary = \"Update %3$s by ID\")\n"
          + "  public ResponseEntity<%3$sEjectedDto> update(\n"
          + "      @PathVariable final %7$s id, @Valid @RequestBody final %3$sEjectedDto request) {\n"
          + "    return ResponseEntity.ok(service.update(id, request));\n"
          + "  }\n\n"
          + "  @DeleteMapping(\"/{id}\")\n"
          + "  @Operation(summary = \"Delete %3$s by ID\")\n"
          + "  public ResponseEntity<Void> deleteById(@PathVariable final %7$s id) {\n"
          + "    service.deleteById(id);\n"
          + "    return ResponseEntity.noContent().build();\n"
          + "  }\n"
          + "}\n";

  /** Format template generating a standalone Service interface. */
  public static final String TEMPLATE_SERVICE =
      "package %1$s;\n\n"
          + "import %2$s.%3$sEjectedDto;\n"
          + "import java.util.List;\n"
          + "%4$s\n"
          + "/** Ejected Service contract for %3$s. */\n"
          + "public interface %3$sEjectedService {\n\n"
          + "  List<%3$sEjectedDto> findAll();\n\n"
          + "  %3$sEjectedDto findById(%5$s id);\n\n"
          + "  %3$sEjectedDto create(%3$sEjectedDto request);\n\n"
          + "  %3$sEjectedDto update(%5$s id, %3$sEjectedDto request);\n\n"
          + "  void deleteById(%5$s id);\n"
          + "}\n";

  /** Format template generating a transactional Spring @Service implementation. */
  public static final String TEMPLATE_SERVICE_IMPL =
      "package %1$s;\n\n"
          + "import %2$s.%3$sEjectedDto;\n"
          + "import %4$s.%3$s;\n"
          + "import %5$s.%3$sEjectedRepository;\n"
          + "import %6$s.%3$sEjectedService;\n"
          + "import java.util.List;\n"
          + "%7$s"
          + "import lombok.RequiredArgsConstructor;\n"
          + "import org.springframework.http.HttpStatus;\n"
          + "import org.springframework.stereotype.Service;\n"
          + "import org.springframework.transaction.annotation.Transactional;\n"
          + "import org.springframework.web.server.ResponseStatusException;\n\n"
          + "/** Ejected transactional Service implementation for %3$s (zero framework lock-in). */\n"
          + "@Service\n"
          + "@RequiredArgsConstructor\n"
          + "@Transactional(readOnly = true)\n"
          + "public class %3$sEjectedServiceImpl implements %3$sEjectedService {\n\n"
          + "  private final %3$sEjectedRepository repository;\n\n"
          + "  @Override\n"
          + "  public List<%3$sEjectedDto> findAll() {\n"
          + "    return repository.findAll().stream().map(%3$sEjectedDto::fromEntity).toList();\n"
          + "  }\n\n"
          + "  @Override\n"
          + "  public %3$sEjectedDto findById(final %8$s id) {\n"
          + "    return repository.findById(id).map(%3$sEjectedDto::fromEntity)\n"
          + "        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, \"%3$s not found\"));\n"
          + "  }\n\n"
          + "  @Override\n"
          + "  @Transactional(rollbackFor = Exception.class)\n"
          + "  public %3$sEjectedDto create(final %3$sEjectedDto request) {\n"
          + "    return %3$sEjectedDto.fromEntity(repository.save(request.toEntity()));\n"
          + "  }\n\n"
          + "  @Override\n"
          + "  @Transactional(rollbackFor = Exception.class)\n"
          + "  public %3$sEjectedDto update(final %8$s id, final %3$sEjectedDto request) {\n"
          + "    final %3$s existing = repository.findById(id)\n"
          + "        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, \"%3$s not found\"));\n"
          + "    final %3$s merged = request.applyMutableFields(existing);\n"
          + "    return %3$sEjectedDto.fromEntity(repository.save(merged));\n"
          + "  }\n\n"
          + "  @Override\n"
          + "  @Transactional(rollbackFor = Exception.class)\n"
          + "  public void deleteById(final %8$s id) {\n"
          + "    repository.deleteById(id);\n"
          + "  }\n"
          + "}\n";

  /** Format template generating a standard Spring Data JpaRepository interface. */
  public static final String TEMPLATE_REPOSITORY =
      "package %1$s;\n\n"
          + "import %2$s.%3$s;\n"
          + "%4$s"
          + "import org.springframework.data.jpa.repository.JpaRepository;\n"
          + "import org.springframework.data.jpa.repository.JpaSpecificationExecutor;\n\n"
          + "/** Ejected Spring Data JPA Repository for %3$s. */\n"
          + "public interface %3$sEjectedRepository\n"
          + "    extends JpaRepository<%3$s, %5$s>, JpaSpecificationExecutor<%3$s> {}\n";

  /** Template header for ejected DTO classes matching filename {@code <Entity>EjectedDto.java}. */
  public static final String TEMPLATE_DTO_HEADER =
      "package %1$s;\n\n"
          + "import %2$s.%3$s;\n"
          + "import com.fasterxml.jackson.annotation.JsonProperty;\n"
          + "import lombok.AllArgsConstructor;\n"
          + "import lombok.Builder;\n"
          + "import lombok.Getter;\n"
          + "import lombok.NoArgsConstructor;\n\n"
          + "/** Ejected immutable-friendly DTO for %3$s. */\n"
          + "@Getter\n"
          + "@Builder(toBuilder = true)\n"
          + "@NoArgsConstructor\n"
          + "@AllArgsConstructor\n"
          + "public class %3$sEjectedDto {\n\n";

  /** Annotation marking read-only system, audit, tenant, and owner fields on ejected DTOs. */
  public static final String ANNOTATION_READ_ONLY_FIELD =
      "  @JsonProperty(access = JsonProperty.Access.READ_ONLY)\n";

  /** Standalone migration checklist filename emitted with ejected artifacts. */
  public static final String FILE_MIGRATION_CHECKLIST = "MIGRATION_CHECKLIST.md";

  /** Markdown checklist reminding adopters to wire RBAC, tenant, and validation rules after ejection. */
  public static final String TEMPLATE_MIGRATION_CHECKLIST =
      "# Ejection Migration Checklist — %1$s\n\n"
          + "1. Replace placeholder authorization with `@PreAuthorize` / Spring Security rules (fail-closed by default).\n"
          + "2. Re-apply `@MultiTenant` tenant scoping and row-level ownership filters in `%1$sEjectedServiceImpl`.\n"
          + "3. Verify `Page<%1$sEjectedDto>` pagination limits before exposing `GET %2$s` publicly.\n"
          + "4. Confirm Jakarta validation annotations (`@NotNull`, `@NotBlank`, `@Size`) match domain rules.\n"
          + "5. Replace hard `repository.deleteById(id)` with soft-delete (`deleted = true`) if using `BaseAuditEntity`.\n"
          + "6. Preserve `@Version` optimistic locking checks and add `@EntityGraph` / `JOIN FETCH` to avoid N+1 queries.\n"
          + "7. Remove unused `@AutoRestController` interface once cutover tests pass.\n";

  /** Line template declaring a typed field inside an ejected DTO. */
  public static final String TEMPLATE_DTO_FIELD = "  private %s %s;\n";

  /** Footer template adding Builder-based {@code fromEntity} header. */
  public static final String TEMPLATE_DTO_MAPPERS_HEADER =
      "\n  public static %1$sEjectedDto fromEntity(final %1$s entity) {\n"
          + "    return %1$sEjectedDto.builder()\n";

  /** Field assignment line template using standard JavaBean {@code getX()} accessor. */
  public static final String TEMPLATE_DTO_FROM_LINE = "        .%1$s(entity.get%2$s())\n";

  /** Field assignment line template using boolean primitive {@code isX()} accessor. */
  public static final String TEMPLATE_DTO_FROM_BOOL_LINE = "        .%1$s(entity.is%2$s())\n";

  /** Closing lines for {@code fromEntity} plus builder-based {@code toEntity} start. */
  public static final String TEMPLATE_DTO_TO_HEADER =
      "        .build();\n  }\n\n"
          + "  public %1$s toEntity() {\n"
          + "    return %1$s.builder()\n";

  /** Field assignment line template inside builder-based {@code toEntity()}. */
  public static final String TEMPLATE_DTO_TO_LINE = "        .%1$s(this.%1$s)\n";

  /** Closing lines for builder-based {@code toEntity()}. */
  public static final String TEMPLATE_DTO_FOOTER = "        .build();\n  }\n}\n";

  /** Closing lines for {@code fromEntity} plus constructor+setter {@code toEntity} start. */
  public static final String TEMPLATE_DTO_TO_SETTER_HEADER =
      "        .build();\n  }\n\n"
          + "  public %1$s toEntity() {\n"
          + "    final %1$s entity = new %1$s();\n";

  /** Assignment line invoking setter inside constructor-based {@code toEntity()}. */
  public static final String TEMPLATE_DTO_TO_SETTER_LINE = "    entity.set%1$s(this.%2$s);\n";

  /** Final closing return and braces for constructor+setter {@code toEntity()}. */
  public static final String TEMPLATE_DTO_TO_SETTER_FOOTER = "    return entity;\n  }\n";

  /** Builder-based {@code applyMutableFields} header preserving audit/version/deleted/ID state. */
  public static final String TEMPLATE_DTO_MERGE_BUILDER_HEADER =
      "\n  public %1$s applyMutableFields(final %1$s existing) {\n"
          + "    return existing.toBuilder()\n";

  /** Builder-based {@code applyMutableFields} footer. */
  public static final String TEMPLATE_DTO_MERGE_BUILDER_FOOTER = "        .build();\n  }\n}\n";

  /** Setter-based {@code applyMutableFields} header preserving audit/version/deleted/ID state. */
  public static final String TEMPLATE_DTO_MERGE_SETTER_HEADER =
      "\n  public %1$s applyMutableFields(final %1$s existing) {\n";

  /** Setter-based {@code applyMutableFields} line. */
  public static final String TEMPLATE_DTO_MERGE_SETTER_LINE = "    existing.set%1$s(this.%2$s);\n";

  /** Setter-based {@code applyMutableFields} footer. */
  public static final String TEMPLATE_DTO_MERGE_SETTER_FOOTER = "    return existing;\n  }\n}\n";

  /** Closing lines for builder-based {@code toEntity()}. */
  public static final String TEMPLATE_DTO_BUILDER_CLOSE = "        .build();\n  }\n";

  /** Import line template for non-{@code java.lang} primary key classes. */
  public static final String TEMPLATE_IMPORT_LINE = "import %s;\n";

  /** Java {@code java.lang.} prefix omitted from explicit imports. */
  public static final String PREFIX_JAVA_LANG = "java.lang.";

  /** Fallback primary key simple type name when entity lacks {@code @Id}. */
  public static final String DEFAULT_ID_TYPE_NAME = "UUID";

  /** Fallback primary key import line when entity lacks {@code @Id}. */
  public static final String DEFAULT_ID_IMPORT_LINE = "import java.util.UUID;\n";

  /** Annotation simple name indicating entity supports Lombok {@code toBuilder = true}. */
  public static final String METHOD_TO_BUILDER = "toBuilder";

  /** Immutable audit/system/scope fields excluded from {@code applyMutableFields} merge updates. */
  public static final java.util.Set<String> PROTECTED_AUDIT_FIELDS =
      java.util.Set.of(
          "id",
          "createdAt",
          "createdBy",
          "updatedAt",
          "updatedBy",
          "deleted",
          "version",
          "tenantId",
          "ownerId");

  /** Serial version UID field name ignored during DTO generation. */
  public static final String FIELD_SERIAL_VERSION_UID = "serialVersionUID";

  /** Synthetic JaCoCo/Kotlin field prefix ignored during DTO generation. */
  public static final String PREFIX_DOLLAR_SYNTHETIC = "$";

  /** Package prefix identifying Jakarta Bean Validation constraint annotations. */
  public static final String PREFIX_JAKARTA_CONSTRAINTS = "jakarta.validation.constraints.";

  /** Annotation line indentation prefix inside generated standalone DTOs. */
  public static final String PREFIX_INDENT_ANNOTATION = "  @";

  /** Annotation attribute name skipped unless customized. */
  public static final String ATTR_GROUPS = "groups";

  /** Annotation attribute name skipped unless customized. */
  public static final String ATTR_PAYLOAD = "payload";

  /** Annotation attribute name skipped when using framework default message keys. */
  public static final String ATTR_MESSAGE = "message";

  /** Opening parenthesis for generated annotation parameters. */
  public static final String ANN_OPEN_PAREN = "(";

  /** Closing parenthesis for generated annotation parameters. */
  public static final String ANN_CLOSE_PAREN = ")";

  /** Comma separator between generated annotation attributes. */
  public static final String ANN_ATTR_SEP = ", ";

  /** Assignment token inside generated annotation attributes. */
  public static final String ANN_ATTR_EQ = " = ";

  /** Quoted string wrapper inside generated annotation attributes. */
  public static final String ANN_QUOTE = "\"";

  /** Newline token inside generated DTO source buffers. */
  public static final String DTO_NEWLINE = "\n";
}
