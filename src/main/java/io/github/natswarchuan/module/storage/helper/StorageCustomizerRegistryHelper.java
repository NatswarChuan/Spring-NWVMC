package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.customization.dto.StorageCustomizerContextDto;
import io.github.natswarchuan.customization.customizer.StorageCustomizer;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper component coordinating discovery and execution of registered {@link StorageCustomizer} SPI beans.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
public final class StorageCustomizerRegistryHelper {

  private final List<StorageCustomizer> customizers;

  /**
   * Default constructor initializing an empty customizer list when no customizers are registered.
   */
  public StorageCustomizerRegistryHelper() {
    this.customizers = Collections.emptyList();
  }

  /**
   * Constructs the registry helper injecting all discovered storage customizer beans.
   *
   * @param customizers list of registered storage customizers (may be empty)
   */
  public StorageCustomizerRegistryHelper(final List<StorageCustomizer> customizers) {
    if (Objects.isNull(customizers)) {
      this.customizers = Collections.emptyList();
    } else {
      this.customizers = Collections.unmodifiableList(customizers);
    }
  }

  /**
   * Applies all discovered storage customizers sequentially against the provided context DTO.
   *
   * @param contextDto customization context to modify
   */
  public void applyCustomizers(final StorageCustomizerContextDto contextDto) {
    if (Objects.isNull(contextDto)) {
      return;
    }
    if (customizers.isEmpty()) {
      return;
    }
    for (final StorageCustomizer customizer : customizers) {
      if (Objects.nonNull(customizer)) {
        customizer.customizeStorageContext(contextDto);
      }
    }
  }

  /**
   * Returns the count of actively registered customizers.
   *
   * @return number of customizer beans discovered
   */
  public int getCustomizerCount() {
    return customizers.size();
  }
}

