package io.github.natswarchuan.module.storage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating outbound file content, binary stream, and HTTP headers.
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
@Schema(description = "Outbound file download payload and streaming container")
public class FileDownloadDto {

  @Schema(description = "Unique UUIDv7 file identifier", example = "0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
  private String fileId;

  @Schema(description = "File name for Content-Disposition header", example = "document.pdf")
  private String fileName;

  @Schema(description = "MIME content type", example = "application/pdf")
  private String contentType;

  @Schema(description = "Content length in bytes", example = "2048")
  private long contentLength;

  @Schema(description = "ETag / SHA-256 hash", example = "b10a8db164e0754105b7a99be72e3fe5")
  private String etag;

  @Schema(description = "Last modification timestamp")
  private LocalDateTime lastModified;

  @Schema(description = "Custom metadata tags")
  private Map<String, String> metadata;

  /** Binary input stream for progressive streaming response. */
  private InputStream contentStream;

  /** Pre-buffered byte array payload if stream is fully read into memory. */
  private byte[] contentBytes;
}

