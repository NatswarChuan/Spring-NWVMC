package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Strongly-typed context for Group 2: Core Platform &amp; Generative AI Customization.
 *
 * <p>Covers Spring Boot and Spring AI.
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
@Schema(description = "Core Platform and Generative AI Customization Context")
public class PlatformAiCustomizerContextDto {

  @Schema(description = "Spring Boot startup banner mode (OFF, CONSOLE, LOG)", example = "CONSOLE")
  private String bootBannerMode;

  @Schema(description = "Whether Spring Boot lazy bean initialization is active", example = "false")
  private Boolean lazyInitialization;

  @Schema(description = "Spring AI Generative Model Provider", example = "Ollama")
  private String aiModelProvider;

  @Schema(description = "Spring AI embedding model identifier", example = "text-embedding-3-small")
  private String aiEmbeddingModel;

  @Schema(description = "Model temperature parameter (0.0 to 1.0)", example = "0.7")
  private Double aiTemperature;

  @Schema(description = "Maximum output tokens permitted per AI invocation", example = "2048")
  private Integer aiMaxTokens;

  @Schema(description = "Vector database target collection or table name", example = "knowledge_embeddings")
  private String vectorStoreCollectionName;
}

