package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.customization.dto.StorageCustomizerContextDto;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.provider.FileStorageProvider;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise resolver selecting the active {@link FileStorageProvider} based on declarative properties and customizers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
public final class StorageProviderResolverHelper {

  private final FileStorageProperties properties;
  private final StorageCustomizerRegistryHelper customizerRegistryHelper;
  private final List<FileStorageProvider> availableProviders;

  /**
   * Constructs the provider resolver injecting properties, customizers, and registered providers.
   *
   * @param properties storage properties
   * @param customizerRegistryHelper storage customizers
   * @param availableProviders list of discovered file storage providers
   */
  public StorageProviderResolverHelper(
      final FileStorageProperties properties,
      final StorageCustomizerRegistryHelper customizerRegistryHelper,
      final List<FileStorageProvider> availableProviders) {
    this.properties = properties;
    this.customizerRegistryHelper = customizerRegistryHelper;
    this.availableProviders = availableProviders;
  }

  /**
   * Resolves the primary active {@link FileStorageProvider} implementation.
   *
   * @return active storage provider instance
   */
  public FileStorageProvider resolveActiveProvider() {
    final StorageCustomizerContextDto contextDto = StorageCustomizerContextDto.builder()
        .providerType(properties.getProvider())
        .maxFileSizeBytes(properties.getMaxFileSize())
        .build();

    if (Objects.nonNull(customizerRegistryHelper)) {
      customizerRegistryHelper.applyCustomizers(contextDto);
    }

    final String selectedType = resolveSelectedProviderType(contextDto);
    return findProviderByType(selectedType);
  }

  /**
   * Resolves the selected provider type string with normalization.
   *
   * @param contextDto customization context
   * @return normalized provider type (LOCAL, S3, GCS)
   */
  public String resolveSelectedProviderType(final StorageCustomizerContextDto contextDto) {
    if (Objects.nonNull(contextDto)) {
      if (Objects.nonNull(contextDto.getProviderType())) {
        final String customType = contextDto.getProviderType().trim().toUpperCase();
        if (!customType.isEmpty()) {
          return customType;
        }
      }
    }
    if (Objects.nonNull(properties)) {
      if (Objects.nonNull(properties.getProvider())) {
        final String propType = properties.getProvider().trim().toUpperCase();
        if (!propType.isEmpty()) {
          return propType;
        }
      }
    }
    return StorageConstant.PROVIDER_LOCAL;
  }

  /**
   * Matches a provider type against the list of available provider beans.
   *
   * @param providerType target provider identifier
   * @return matched provider bean
   */
  public FileStorageProvider findProviderByType(final String providerType) {
    if (Objects.nonNull(availableProviders)) {
      for (final FileStorageProvider provider : availableProviders) {
        if (Objects.nonNull(provider)) {
          if (provider.getProviderType().equalsIgnoreCase(providerType)) {
            return provider;
          }
        }
      }
    }
    // Fallback: look for LOCAL provider
    if (Objects.nonNull(availableProviders)) {
      for (final FileStorageProvider provider : availableProviders) {
        if (Objects.nonNull(provider)) {
          if (provider.getProviderType().equalsIgnoreCase(StorageConstant.PROVIDER_LOCAL)) {
            return provider;
          }
        }
      }
    }
    throw new StorageConfigurationException("provider", "No matching FileStorageProvider found for type: " + providerType);
  }
}

