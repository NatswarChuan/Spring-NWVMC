package io.github.natswarchuan.module.storage.dto;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import java.nio.file.Path;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating inputs for local storage tenant namespace ACL verification.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class LocalTenantAclCheckDto {

  /** Active storage configuration properties. */
  private final FileStorageProperties properties;

  /** Canonical base directory of local storage. */
  private final Path baseDirectory;

  /** Resolved candidate target file path. */
  private final Path resolvedFilePath;

  /** External file identifier used in audit/error messages. */
  private final String fileIdentifier;
}
