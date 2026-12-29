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

  /**
   * Dedicated HMAC-SHA256 signing secret ({@code >= 32} UTF-8 bytes) for local presigned download
   * URLs. Must NOT reuse {@code JWT_SECRET}. Empty default fails closed when signing URLs.
   */
  private String signingSecret = io.github.natswarchuan.common.constant.CommonConstant.EMPTY_STRING;

  /** Path prefix serving cryptographically verified local presigned downloads. */
  private String signedDownloadPath =
      io.github.natswarchuan.module.storage.constant.StorageConstant.DEFAULT_LOCAL_SIGNED_PATH;

  /** Maximum directory walk depth when locating files beneath {@link #baseDir}. */
  private int maxWalkDepth = StorageConstant.DEFAULT_MAX_LOCAL_WALK_DEPTH;
}

