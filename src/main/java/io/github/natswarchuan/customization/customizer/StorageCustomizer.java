package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.StorageCustomizerContextDto;

/**
 * SPI Customizer for File Storage Subsystem (Local Disk, AWS S3, Google Cloud Storage).
 *
 * <p>Implementations can be registered as Spring Beans to customize storage configurations,
 * endpoints, bucket routing, and upload limits programmatically without modifying core logic.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
public interface StorageCustomizer {

  /**
   * Customizes the file storage subsystem context.
   *
   * @param contextDto strongly-typed storage customization context
   */
  default void customizeStorageContext(final StorageCustomizerContextDto contextDto) {
    // Default no-op for custom implementors
  }
}

