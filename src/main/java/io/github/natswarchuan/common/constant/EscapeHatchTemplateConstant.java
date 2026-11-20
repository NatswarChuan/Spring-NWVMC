package io.github.natswarchuan.common.constant;

/**
 * Pure source-generation templates used by {@code ControllerEjectionGeneratorUtil} to synthesize
 * standalone, zero-lock-in Spring Boot 3 Controller, Service, ServiceImpl, Repository, and DTO
 * files.
 *
 * @author NatswarChuan
 * @version 0.0.3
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
          + "import %2$s.%3$sDto;\n"
          + "import %4$s.%3$sEjectedService;\n"
          + "import io.swagger.v3.oas.annotations.Operation;\n"
          + "import io.swagger.v3.oas.annotations.tags.Tag;\n"
          + "import jakarta.validation.Valid;\n"
          + "import java.util.List;\n"
          + "import java.util.UUID;\n"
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
          + "  public ResponseEntity<List<%3$sDto>> findAll() {\n"
          + "    return ResponseEntity.ok(service.findAll());\n"
          + "  }\n\n"
          + "  @GetMapping(\"/{id}\")\n"
          + "  @Operation(summary = \"Find %3$s by UUID\")\n"
          + "  public ResponseEntity<%3$sDto> findById(@PathVariable final UUID id) {\n"
          + "    return ResponseEntity.ok(service.findById(id));\n"
          + "  }\n\n"
          + "  @PostMapping\n"
          + "  @Operation(summary = \"Create a new %3$s\")\n"
          + "  public ResponseEntity<%3$sDto> create(@Valid @RequestBody final %3$sDto request) {\n"
          + "    return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));\n"
          + "  }\n\n"
          + "  @PutMapping(\"/{id}\")\n"
          + "  @Operation(summary = \"Update %3$s by UUID\")\n"
          + "  public ResponseEntity<%3$sDto> update(\n"
          + "      @PathVariable final UUID id, @Valid @RequestBody final %3$sDto request) {\n"
          + "    return ResponseEntity.ok(service.update(id, request));\n"
          + "  }\n\n"
          + "  @DeleteMapping(\"/{id}\")\n"
          + "  @Operation(summary = \"Delete %3$s by UUID\")\n"
          + "  public ResponseEntity<Void> deleteById(@PathVariable final UUID id) {\n"
          + "    service.deleteById(id);\n"
          + "    return ResponseEntity.noContent().build();\n"
          + "  }\n"
          + "}\n";

  /** Format template generating a standalone Service interface. */
  public static final String TEMPLATE_SERVICE =
      "package %1$s;\n\n"
          + "import %2$s.%3$sDto;\n"
          + "import java.util.List;\n"
          + "import java.util.UUID;\n\n"
          + "/** Ejected Service contract for %3$s. */\n"
          + "public interface %3$sEjectedService {\n\n"
          + "  List<%3$sDto> findAll();\n\n"
          + "  %3$sDto findById(UUID id);\n\n"
          + "  %3$sDto create(%3$sDto request);\n\n"
          + "  %3$sDto update(UUID id, %3$sDto request);\n\n"
          + "  void deleteById(UUID id);\n"
          + "}\n";

  /** Format template generating a transactional Spring @Service implementation. */
  public static final String TEMPLATE_SERVICE_IMPL =
      "package %1$s;\n\n"
          + "import %2$s.%3$sDto;\n"
          + "import %4$s.%3$s;\n"
          + "import %5$s.%3$sEjectedRepository;\n"
          + "import %6$s.%3$sEjectedService;\n"
          + "import java.util.List;\n"
          + "import java.util.UUID;\n"
          + "import lombok.RequiredArgsConstructor;\n"
          + "import org.springframework.stereotype.Service;\n"
          + "import org.springframework.transaction.annotation.Transactional;\n\n"
          + "/** Ejected transactional Service implementation for %3$s. */\n"
          + "@Service\n"
          + "@RequiredArgsConstructor\n"
          + "@Transactional(readOnly = true)\n"
          + "public class %3$sEjectedServiceImpl implements %3$sEjectedService {\n\n"
          + "  private final %3$sEjectedRepository repository;\n\n"
          + "  @Override\n"
          + "  public List<%3$sDto> findAll() {\n"
          + "    return repository.findAll().stream().map(%3$sDto::fromEntity).toList();\n"
          + "  }\n\n"
          + "  @Override\n"
          + "  public %3$sDto findById(final UUID id) {\n"
          + "    return repository.findById(id).map(%3$sDto::fromEntity).orElseThrow();\n"
          + "  }\n\n"
          + "  @Override\n"
          + "  @Transactional(rollbackFor = Exception.class)\n"
          + "  public %3$sDto create(final %3$sDto request) {\n"
          + "    return %3$sDto.fromEntity(repository.save(request.toEntity()));\n"
          + "  }\n\n"
          + "  @Override\n"
          + "  @Transactional(rollbackFor = Exception.class)\n"
          + "  public %3$sDto update(final UUID id, final %3$sDto request) {\n"
          + "    repository.findById(id).orElseThrow();\n"
          + "    return %3$sDto.fromEntity(repository.save(request.toEntity()));\n"
          + "  }\n\n"
          + "  @Override\n"
          + "  @Transactional(rollbackFor = Exception.class)\n"
          + "  public void deleteById(final UUID id) {\n"
          + "    repository.deleteById(id);\n"
          + "  }\n"
          + "}\n";

  /** Format template generating a standard Spring Data JpaRepository interface. */
  public static final String TEMPLATE_REPOSITORY =
      "package %1$s;\n\n"
          + "import %2$s.%3$s;\n"
          + "import java.util.UUID;\n"
          + "import org.springframework.data.jpa.repository.JpaRepository;\n"
          + "import org.springframework.data.jpa.repository.JpaSpecificationExecutor;\n\n"
          + "/** Ejected Spring Data JPA Repository for %3$s. */\n"
          + "public interface %3$sEjectedRepository\n"
          + "    extends JpaRepository<%3$s, UUID>, JpaSpecificationExecutor<%3$s> {}\n";

  /** Template header for ejected DTO classes. */
  public static final String TEMPLATE_DTO_HEADER =
      "package %1$s;\n\n"
          + "import %2$s.%3$s;\n"
          + "import lombok.AllArgsConstructor;\n"
          + "import lombok.Builder;\n"
          + "import lombok.Getter;\n"
          + "import lombok.NoArgsConstructor;\n\n"
          + "/** Ejected immutable-friendly DTO for %3$s. */\n"
          + "@Getter\n"
          + "@Builder(toBuilder = true)\n"
          + "@NoArgsConstructor\n"
          + "@AllArgsConstructor\n"
          + "public class %3$sDto {\n\n";

  /** Line template declaring a typed field inside an ejected DTO. */
  public static final String TEMPLATE_DTO_FIELD = "  private %s %s;\n";

  /** Footer template adding Builder-based {@code fromEntity} and {@code toEntity} mappers. */
  public static final String TEMPLATE_DTO_MAPPERS_HEADER =
      "\n  public static %1$sDto fromEntity(final %1$s entity) {\n"
          + "    return %1$sDto.builder()\n";

  /** Field assignment line template inside DTO mapper builders. */
  public static final String TEMPLATE_DTO_FROM_LINE = "        .%1$s(entity.get%2$s())\n";

  /** Closing lines for fromEntity plus toEntity start. */
  public static final String TEMPLATE_DTO_TO_HEADER =
      "        .build();\n  }\n\n"
          + "  public %1$s toEntity() {\n"
          + "    return %1$s.builder()\n";

  /** Field assignment line template inside {@code toEntity()}. */
  public static final String TEMPLATE_DTO_TO_LINE = "        .%1$s(this.%1$s)\n";

  /** Final closing brace block for ejected DTO class. */
  public static final String TEMPLATE_DTO_FOOTER = "        .build();\n  }\n}\n";

  /** Serial version UID field name ignored during DTO generation. */
  public static final String FIELD_SERIAL_VERSION_UID = "serialVersionUID";

  /** Synthetic JaCoCo/Kotlin field prefix ignored during DTO generation. */
  public static final String PREFIX_DOLLAR_SYNTHETIC = "$";
}
