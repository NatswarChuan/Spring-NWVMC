package io.github.natswarchuan.module.storage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating the outcome of a file deletion operation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "File deletion outcome descriptor")
public class FileDeleteResultDto {

  @Schema(description = "Identifier of deleted file", example = "0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
  private String fileIdentifier;

  @Schema(description = "Whether the file was found and deleted", example = "true")
  private boolean deleted;

  @Schema(description = "Storage provider type", example = "LOCAL")
  private String provider;
}

