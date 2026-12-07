package io.github.natswarchuan.module.storage.provider;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies {@link GoogleCloudStorageProvider} fails fast with {@link StorageConfigurationException}
 * instead of fabricating fake upload URLs or no-op responses.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
class GoogleCloudStorageProviderTest {

  private GoogleCloudStorageProvider provider;

  @BeforeEach
  void setUp() {
    final FileStorageProperties properties = new FileStorageProperties();
    properties.getGcs().setBucketName("gcs-test-bucket");
    properties.getGcs().setProjectId("test-project");
    provider = new GoogleCloudStorageProvider(properties);
  }

  @Test
  @DisplayName("GCS operations fail closed with StorageConfigurationException when unconfigured")
  void testAllOperationsFailClosedWhenUnconfigured() {
    final byte[] content = "GCS Object Data".getBytes(StandardCharsets.UTF_8);
    final FileUploadRequestDto requestDto =
        FileUploadRequestDto.builder()
            .originalFileName("data.csv")
            .contentType("text/csv")
            .contentBytes(content)
            .sizeBytes(content.length)
            .build();
    final PresignedUrlRequestDto presignedReq =
        PresignedUrlRequestDto.builder()
            .fileIdentifier("export-file.csv")
            .httpMethod("GET")
            .expirationSeconds(900L)
            .build();

    assertThatThrownBy(() -> provider.upload(requestDto))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> provider.download("export-file.csv"))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> provider.delete("export-file.csv"))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> provider.exists("export-file.csv"))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> provider.getMetadata("export-file.csv"))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> provider.generatePresignedUrl(presignedReq))
        .isInstanceOf(StorageConfigurationException.class);
  }

  @Test
  @DisplayName("upload and download null guards throw StorageException")
  void testNullGuards() {
    assertThatThrownBy(() -> provider.upload(null)).isInstanceOf(StorageException.class);
    assertThatThrownBy(() -> provider.download(null)).isInstanceOf(StorageException.class);
  }
}
