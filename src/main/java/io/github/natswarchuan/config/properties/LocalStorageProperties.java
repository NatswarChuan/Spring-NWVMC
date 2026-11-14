package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.module.storage.constant.StorageConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for local disk file storage.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
@Setter
public class LocalStorageProperties {

  /** Base root directory on the local filesystem for storing files. */
  private String baseDir = StorageConstant.DEFAULT_LOCAL_BASE_DIR;

  /** Automatically create the base directory if it does not already exist. */
  private boolean createDirIfMissing = true;

  /** URL prefix prepended to generate direct download URLs. */
  private String urlPrefix = StorageConstant.DEFAULT_LOCAL_URL_PREFIX;
}

