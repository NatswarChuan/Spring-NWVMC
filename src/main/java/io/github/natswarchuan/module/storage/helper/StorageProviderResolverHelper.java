package io.github.natswarchuan.module.storage.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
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
    assertStorageEnabled();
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
   * Enforces the master {@code app.framework.storage.enabled} kill-switch before dispatching
   * storage operations.
   */
  public void assertStorageEnabled() {
    if (Objects.isNull(properties)) {
      return;
    }
    if (!properties.isEnabled()) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_PREFIX_STORAGE, StorageConstant.ERR_STORAGE_DISABLED);
    }
  }

  /**
   * Resolves the selected provider type string with normalization.
   *
   * @param contextDto customization context
   * @return normalized provider type (LOCAL, S3, GCS)
   */
  public String resolveSelectedProviderType(final StorageCustomizerContextDto contextDto) {
    final String customType = resolveCustomContextProviderType(contextDto);
    if (Objects.nonNull(customType)) {
      return customType;
    }
    final String propType = resolvePropertyProviderType();
    if (Objects.nonNull(propType)) {
      return propType;
    }
    return StorageConstant.PROVIDER_LOCAL;
  }

  /**
   * Extracts and normalizes the provider type overridden by customizers.
   *
   * @param contextDto customization context
   * @return normalized provider name or {@code null}
   */
  public String resolveCustomContextProviderType(final StorageCustomizerContextDto contextDto) {
    if (Objects.isNull(contextDto)) {
      return null;
    }
    return normalizeProviderName(contextDto.getProviderType());
  }

  /**
   * Extracts and normalizes the configured default provider property.
   *
   * @return normalized provider name or {@code null}
   */
  public String resolvePropertyProviderType() {
    if (Objects.isNull(properties)) {
      return null;
    }
    return normalizeProviderName(properties.getProvider());
  }

  /**
   * Trims and upper-cases a storage provider identifier if present and non-blank.
   *
   * @param rawProvider raw provider identifier
   * @return normalized provider name or {@code null}
   */
  public String normalizeProviderName(final String rawProvider) {
    if (Objects.isNull(rawProvider)) {
      return null;
    }
    final String trimmed = rawProvider.trim().toUpperCase(java.util.Locale.ROOT);
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed;
  }

  /**
   * Matches a provider type against the list of available provider beans.
   *
   * @param providerType target provider identifier
   * @return matched provider bean
   */
  public FileStorageProvider findProviderByType(final String providerType) {
    final FileStorageProvider matched = findMatchingProviderByType(providerType);
    if (Objects.nonNull(matched)) {
      return matched;
    }
    final FileStorageProvider localFallback =
        findMatchingProviderByType(StorageConstant.PROVIDER_LOCAL);
    if (Objects.nonNull(localFallback)) {
      return localFallback;
    }
    throw new StorageConfigurationException(
        CommonConstant.STR_PROVIDER,
        CommonConstant.STR_NO_MATCHING_FILE_STORAGE_PROVIDER_FO + providerType);
  }

  /**
   * Scans registered storage provider beans for a case-insensitive type match.
   *
   * @param targetType target storage provider identifier
   * @return matching {@link FileStorageProvider} or {@code null}
   */
  public FileStorageProvider findMatchingProviderByType(final String targetType) {
    if (Objects.isNull(availableProviders)) {
      return null;
    }
    for (final FileStorageProvider provider : availableProviders) {
      if (Objects.isNull(provider)) {
        continue;
      }
      if (provider.getProviderType().equalsIgnoreCase(targetType)) {
        return provider;
      }
    }
    return null;
  }
}

