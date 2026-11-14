package io.github.natswarchuan.module.storage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.InputStream;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating inbound file upload parameters and binary stream content.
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
@Schema(description = "Inbound file upload request payload")
public class FileUploadRequestDto {

  @Schema(description = "Original filename with extension", example = "report.pdf")
  private String originalFileName;

  @Schema(description = "MIME content type", example = "application/pdf")
  private String contentType;

  @Schema(description = "Total file size in bytes", example = "1048576")
  private long sizeBytes;

  @Schema(description = "Optional sub-folder or partition path", example = "documents/2026")
  private String folderPath;

  @Schema(description = "Optional custom metadata key-value tags")
  private Map<String, String> metadata;

  /** Binary input stream of the file content. */
  private InputStream contentStream;

  /** Optional byte array payload if stream is pre-buffered. */
  private byte[] contentBytes;
}

