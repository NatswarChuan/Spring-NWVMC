package io.github.natswarchuan.module.storage.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.customization.dto.StorageCustomizerContextDto;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.provider.FileStorageProvider;
import io.github.natswarchuan.module.storage.provider.LocalDiskStorageProvider;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class StorageProviderResolverHelperTest {

  private FileStorageProperties properties;
  private StorageCustomizerRegistryHelper customizerRegistryHelper;
  private FileStorageProvider localProvider;
  private FileStorageProvider s3Provider;
  private StorageProviderResolverHelper resolverHelper;

  @BeforeEach
  void setUp() {
    properties = new FileStorageProperties();
    customizerRegistryHelper = new StorageCustomizerRegistryHelper(Collections.emptyList());

    localProvider = Mockito.mock(FileStorageProvider.class);
    Mockito.when(localProvider.getProviderType()).thenReturn(StorageConstant.PROVIDER_LOCAL);

    s3Provider = Mockito.mock(FileStorageProvider.class);
    Mockito.when(s3Provider.getProviderType()).thenReturn(StorageConstant.PROVIDER_S3);

    resolverHelper = new StorageProviderResolverHelper(
        properties,
        customizerRegistryHelper,
        List.of(localProvider, s3Provider)
    );
  }

  @Test
  @DisplayName("resolveActiveProvider should resolve LOCAL by default")
  void testResolveDefaultLocal() {
    properties.setProvider(StorageConstant.PROVIDER_LOCAL);
    final FileStorageProvider resolved = resolverHelper.resolveActiveProvider();
    assertThat(resolved).isSameAs(localProvider);
  }

  @Test
  @DisplayName("resolveActiveProvider should resolve S3 when configured")
  void testResolveS3() {
    properties.setProvider(StorageConstant.PROVIDER_S3);
    final FileStorageProvider resolved = resolverHelper.resolveActiveProvider();
    assertThat(resolved).isSameAs(s3Provider);
  }

  @Test
  @DisplayName("resolveSelectedProviderType should prioritize customizer override")
  void testResolveWithCustomizerOverride() {
    final StorageCustomizerContextDto contextDto = StorageCustomizerContextDto.builder()
        .providerType(StorageConstant.PROVIDER_S3)
        .build();

    final String resolved = resolverHelper.resolveSelectedProviderType(contextDto);
    assertThat(resolved).isEqualTo(StorageConstant.PROVIDER_S3);
  }

  @Test
  @DisplayName("findProviderByType should throw when no provider matches and fallback fails")
  void testFindProviderByTypeNotFound() {
    final StorageProviderResolverHelper emptyResolver = new StorageProviderResolverHelper(
        properties,
        customizerRegistryHelper,
        Collections.emptyList()
    );

    assertThatThrownBy(() -> emptyResolver.findProviderByType("UNKNOWN"))
        .isInstanceOf(StorageConfigurationException.class);
  }
}

