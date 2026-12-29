package io.github.natswarchuan.module.storage.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StorageFileNotFoundException;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StorageMimeTypeHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LocalDiskStorageProviderTest {

  private Path tempDir;
  private FileStorageProperties properties;
  private LocalDiskStorageProvider provider;

  @BeforeEach
  void setUp() throws Exception {
    tempDir = Files.createTempDirectory("local-storage-test");
    properties = new FileStorageProperties();
    properties.getLocal().setBaseDir(tempDir.toString());
    properties.getLocal().setSigningSecret("test-local-signing-secret-must-be-at-least-32-bytes!!");

    final StorageChecksumHelper checksumHelper = new StorageChecksumHelper();
    final StoragePathSanitizerHelper pathSanitizerHelper = new StoragePathSanitizerHelper();
    final StorageMimeTypeHelper mimeTypeHelper = new StorageMimeTypeHelper();

    provider = new LocalDiskStorageProvider(properties, checksumHelper, pathSanitizerHelper, mimeTypeHelper);
  }

  @AfterEach
  void tearDown() throws Exception {
    if (Files.exists(tempDir)) {
      Files.walk(tempDir)
          .sorted(Comparator.reverseOrder())
          .map(Path::toFile)
          .forEach(File::delete);
    }
  }

  @Test
  @DisplayName("upload, download, metadata, exists, and delete should execute full lifecycle")
  void testFullLifecycle() {
    final byte[] payload = "Hello File Storage".getBytes(StandardCharsets.UTF_8);
    final FileUploadRequestDto uploadRequest = FileUploadRequestDto.builder()
        .originalFileName("notes.txt")
        .contentType("text/plain")
        .contentBytes(payload)
        .sizeBytes(payload.length)
        .folderPath("sub")
        .build();

    final FileUploadResultDto uploadResult = provider.upload(uploadRequest);
    assertThat(uploadResult.getFileId()).isNotNull();
    assertThat(uploadResult.getStoredFileName()).contains("notes.txt");
    assertThat(uploadResult.getProvider()).isEqualTo("LOCAL");

    final String fileId = uploadResult.getFileId();

    assertThat(provider.exists(fileId)).isTrue();

    final FileDownloadDto downloadDto = provider.download(fileId);
    assertThat(downloadDto.getFileName()).isEqualTo("notes.txt");
    assertThat(new String(downloadDto.getContentBytes(), StandardCharsets.UTF_8)).isEqualTo("Hello File Storage");

    final FileMetadataDto metadata = provider.getMetadata(fileId);
    assertThat(metadata.getSizeBytes()).isEqualTo(payload.length);
    assertThat(metadata.getContentType()).isEqualTo("text/plain");

    final PresignedUrlResponseDto presigned = provider.generatePresignedUrl(
        PresignedUrlRequestDto.builder()
            .fileIdentifier(fileId)
            .httpMethod("GET")
            .expirationSeconds(300L)
            .build()
    );
    assertThat(presigned.getPresignedUrl()).contains(fileId);
    assertThat(presigned.getPresignedUrl()).contains("expires=");
    assertThat(presigned.getPresignedUrl()).contains("sig=");

    final FileDeleteResultDto deleteResult = provider.delete(fileId);
    assertThat(deleteResult.isDeleted()).isTrue();
    assertThat(provider.exists(fileId)).isFalse();
  }

  @Test
  @DisplayName("download non-existing file should throw StorageFileNotFoundException")
  void testDownloadNotFound() {
    assertThatThrownBy(() -> provider.download("non-existent-id"))
        .isInstanceOf(StorageFileNotFoundException.class);
  }

  @Test
  @DisplayName("upload with null request should throw StorageException")
  void testUploadNullGuard() {
    assertThatThrownBy(() -> provider.upload(null))
        .isInstanceOf(StorageException.class);
  }

  @Test
  @DisplayName("CWE-22 blocks path traversal, absolute paths, and prevents substring file deletion")
  void testPathConfinementAndExactIdentifierMatch() {
    final byte[] payload = "secret".getBytes(StandardCharsets.UTF_8);
    assertThatThrownBy(
            () ->
                provider.upload(
                    FileUploadRequestDto.builder()
                        .originalFileName("doc.txt")
                        .contentBytes(payload)
                        .folderPath("../../etc")
                        .build()))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(
            () ->
                provider.upload(
                    FileUploadRequestDto.builder()
                        .originalFileName("doc.txt")
                        .contentBytes(payload)
                        .folderPath("/absolute/root")
                        .build()))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> provider.download("../escape.txt"))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> provider.delete("sub/nested.txt"))
        .isInstanceOf(StorageConfigurationException.class);

    final FileUploadResultDto uploaded =
        provider.upload(
            FileUploadRequestDto.builder()
                .originalFileName("unique-invoice.txt")
                .contentBytes(payload)
                .build());
    assertThat(provider.delete("invoice").isDeleted()).isFalse();
    assertThat(provider.exists(uploaded.getFileId())).isTrue();
  }
}

