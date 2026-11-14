package io.github.natswarchuan.config;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StorageMimeTypeHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import io.github.natswarchuan.module.storage.helper.StorageProviderResolverHelper;
import io.github.natswarchuan.module.storage.helper.StorageValidationHelper;
import io.github.natswarchuan.module.storage.provider.LocalDiskStorageProvider;
import io.github.natswarchuan.module.storage.service.FileStorageService;
import io.github.natswarchuan.module.storage.service.impl.FileStorageServiceImpl;
import lombok.RequiredArgsConstructor;

/**
 * Enterprise Auto-Configuration bean for the Multi-Provider File Storage Subsystem.
 *
 * <p>Enables declarative zero-boilerplate configuration for Local Disk, AWS S3, and Google Cloud Storage.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@AutoConfigurationBean
@RequiredArgsConstructor
public class FileStorageConfig {

  private final FileStorageProperties properties;

  /**
   * Registers the fallback or default {@link LocalDiskStorageProvider} bean if no provider is explicitly overridden.
   *
   * @param checksumHelper checksum helper
   * @param pathSanitizerHelper sanitizer helper
   * @param mimeTypeHelper mime helper
   * @return local disk storage provider bean
   */
  @AutoBean(primary = true)
  public LocalDiskStorageProvider localDiskStorageProvider(
      final StorageChecksumHelper checksumHelper,
      final StoragePathSanitizerHelper pathSanitizerHelper,
      final StorageMimeTypeHelper mimeTypeHelper) {
    return new LocalDiskStorageProvider(properties, checksumHelper, pathSanitizerHelper, mimeTypeHelper);
  }

  /**
   * Registers the primary {@link FileStorageService} bean delegating to the resolved active provider.
   *
   * @param validationHelper validation helper
   * @param providerResolverHelper provider resolver helper
   * @return file storage service bean
   */
  @AutoBean(primary = true)
  public FileStorageService fileStorageService(
      final StorageValidationHelper validationHelper,
      final StorageProviderResolverHelper providerResolverHelper) {
    return new FileStorageServiceImpl(validationHelper, providerResolverHelper);
  }
}
