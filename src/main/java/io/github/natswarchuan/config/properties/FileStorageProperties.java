package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

/**
 * Enterprise multi-provider storage configuration properties container.
 *
 * <p>Enables declarative selection and credential setup for Local Disk, AWS S3,
 * and Google Cloud Storage via {@code app.framework.storage.*} or {@code controller-to-api.storage.*}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
@Setter
@AutoConfigurationBean(prefix = StorageConstant.CONFIG_PREFIX_STORAGE)
public class FileStorageProperties {

  /** Master toggle enabling or disabling the storage subsystem. */
  private boolean enabled = true;

  /** Active storage provider type (LOCAL, S3, GCS). Defaults to LOCAL. */
  private String provider = StorageConstant.PROVIDER_LOCAL;

  /** Maximum allowable single file upload size in bytes (default: 50MB). */
  private long maxFileSize = StorageConstant.DEFAULT_MAX_FILE_SIZE_BYTES;

  /** Optional list of permitted file extensions (e.g. ["pdf", "png", "jpg", "csv"]). */
  private List<String> allowedExtensions = new ArrayList<>();

  /** Blocked active script/markup extensions rejected by default to prevent stored XSS. */
  private List<String> blockedExtensions =
      new ArrayList<>(StorageConstant.DEFAULT_BLOCKED_EXTENSIONS);

  /** Namespaces uploaded object keys and enforces tenant/owner isolation on read/write routes. */
  private boolean tenantNamespacedKeys = true;

  /** Configuration specifics for Local Disk storage. */
  @NestedConfigurationProperty
  private LocalStorageProperties local = new LocalStorageProperties();

  /** Configuration specifics for AWS S3 and S3-compatible storage. */
  @NestedConfigurationProperty
  private AwsS3StorageProperties s3 = new AwsS3StorageProperties();

  /** Configuration specifics for Google Cloud Storage. */
  @NestedConfigurationProperty
  private GoogleCloudStorageProperties gcs = new GoogleCloudStorageProperties();
}

