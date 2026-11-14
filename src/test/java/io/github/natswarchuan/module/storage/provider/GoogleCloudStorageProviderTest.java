package io.github.natswarchuan.module.storage.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StorageMimeTypeHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GoogleCloudStorageProviderTest {

  private FileStorageProperties properties;
  private GoogleCloudStorageProvider provider;

  @BeforeEach
  void setUp() {
    properties = new FileStorageProperties();
    properties.getGcs().setBucketName("gcs-test-bucket");
    properties.getGcs().setProjectId("test-project");

    final StorageChecksumHelper checksumHelper = new StorageChecksumHelper();
    final StoragePathSanitizerHelper pathSanitizerHelper = new StoragePathSanitizerHelper();
    final StorageMimeTypeHelper mimeTypeHelper = new StorageMimeTypeHelper();

    provider = new GoogleCloudStorageProvider(properties, checksumHelper, pathSanitizerHelper, mimeTypeHelper);
  }

  @Test
  @DisplayName("upload should return result with GCS provider and GCS public download URL")
  void testUpload() {
    final byte[] content = "GCS Object Data".getBytes(StandardCharsets.UTF_8);
    final FileUploadRequestDto requestDto = FileUploadRequestDto.builder()
        .originalFileName("data.csv")
        .contentType("text/csv")
        .contentBytes(content)
        .sizeBytes(content.length)
        .folderPath("exports")
        .build();

    final FileUploadResultDto result = provider.upload(requestDto);
    assertThat(result.getFileId()).isNotNull();
    assertThat(result.getProvider()).isEqualTo("GCS");
    assertThat(result.getDownloadUrl()).contains("storage.googleapis.com/gcs-test-bucket/exports");
  }

  @Test
  @DisplayName("generatePresignedUrl should generate GCS signed URL structure")
  void testGeneratePresignedUrl() {
    final PresignedUrlResponseDto presigned = provider.generatePresignedUrl(
        PresignedUrlRequestDto.builder()
            .fileIdentifier("export-file.csv")
            .httpMethod("GET")
            .expirationSeconds(900L)
            .build()
    );

    assertThat(presigned.getPresignedUrl()).contains("storage.googleapis.com/gcs-test-bucket/export-file.csv");
    assertThat(presigned.getPresignedUrl()).contains("GoogleAccessId=");
  }

  @Test
  @DisplayName("upload with null should throw StorageException")
  void testUploadNullGuard() {
    assertThatThrownBy(() -> provider.upload(null))
        .isInstanceOf(StorageException.class);
  }
}

