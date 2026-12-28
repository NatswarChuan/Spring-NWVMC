package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Strongly-typed context for Group 7: Architecture &amp; Modularity Extensions Customization.
 *
 * <p>Covers Spring Session, Spring Modulith, Spring HATEOAS, Spring Restdocs,
 * Spring Shell, and Spring Flo.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Architecture and Modularity Extensions Customization Context")
public class ArchitectureCustomizerContextDto {

  @Schema(description = "Spring Session storage type (REDIS, JDBC, MONGO, NONE)", example = "REDIS")
  private String sessionStoreType;

  @Schema(description = "HTTP session timeout in seconds", example = "1800")
  private Integer sessionTimeoutSeconds;

  @Schema(description = "Spring Modulith root package name for architectural boundary verification", example = "com.example.implementation")
  private String modulithRootPackage;

  @Schema(description = "Whether to strictly fail builds on circular inter-module dependencies", example = "true")
  private Boolean enforceModulithBoundaries;

  @Schema(description = "Spring HATEOAS base URI for self-describing resource links", example = "https://api.enterprise.com/v1")
  private String hateoasBaseUri;

  @Schema(description = "Directory destination for generated Spring Restdocs snippets", example = "target/generated-snippets")
  private String restdocsOutputDir;

  @Schema(description = "Interactive CLI prompt prefix string for Spring Shell", example = "enterprise-cli:>")
  private String shellPromptText;

  @Schema(description = "Spring Flo visual workflow canvas identifier", example = "pipeline-canvas-main")
  private String floGraphCanvasId;
}

