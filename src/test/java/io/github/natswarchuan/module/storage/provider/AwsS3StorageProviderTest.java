package io.github.natswarchuan.module.storage.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.helper.StorageAwsSigV4Helper;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StorageMimeTypeHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AwsS3StorageProviderTest {

  private FileStorageProperties properties;
  private AwsS3StorageProvider provider;

  @BeforeEach
  void setUp() {
    properties = new FileStorageProperties();
    properties.getS3().setBucketName("test-bucket");
    properties.getS3().setRegion("us-east-1");
    properties.getS3().setAccessKey("AKIAIOSFODNN7EXAMPLE");
    properties.getS3().setSecretKey("wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY");

    final StorageChecksumHelper checksumHelper = new StorageChecksumHelper();
    final StoragePathSanitizerHelper pathSanitizerHelper = new StoragePathSanitizerHelper();
    final StorageMimeTypeHelper mimeTypeHelper = new StorageMimeTypeHelper();
    final StorageAwsSigV4Helper sigV4Helper = new StorageAwsSigV4Helper(checksumHelper);

    provider = new AwsS3StorageProvider(properties, sigV4Helper, checksumHelper, pathSanitizerHelper, mimeTypeHelper);
  }

  @Test
  @DisplayName("upload should return result with S3 provider and presigned download URL")
  void testUpload() {
    final byte[] content = "S3 Object Data".getBytes(StandardCharsets.UTF_8);
    final FileUploadRequestDto requestDto = FileUploadRequestDto.builder()
        .originalFileName("report.pdf")
        .contentType("application/pdf")
        .contentBytes(content)
        .sizeBytes(content.length)
        .folderPath("reports/2026")
        .build();

    final FileUploadResultDto result = provider.upload(requestDto);
    assertThat(result.getFileId()).isNotNull();
    assertThat(result.getProvider()).isEqualTo("S3");
    assertThat(result.getStoragePath()).contains("test-bucket/reports/2026");
    assertThat(result.getDownloadUrl()).contains("X-Amz-Signature");
  }

  @Test
  @DisplayName("generatePresignedUrl should generate authentic S3 SigV4 URL")
  void testGeneratePresignedUrl() {
    final PresignedUrlResponseDto presigned = provider.generatePresignedUrl(
        PresignedUrlRequestDto.builder()
            .fileIdentifier("my-object-key.pdf")
            .httpMethod("GET")
            .expirationSeconds(600L)
            .build()
    );

    assertThat(presigned.getPresignedUrl()).contains("test-bucket");
    assertThat(presigned.getPresignedUrl()).contains("X-Amz-Credential");
  }

  @Test
  @DisplayName("upload with null should throw StorageException")
  void testUploadNullGuard() {
    assertThatThrownBy(() -> provider.upload(null))
        .isInstanceOf(StorageException.class);
  }
}

