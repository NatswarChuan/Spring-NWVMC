package io.github.natswarchuan.module.storage.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.helper.StorageProviderResolverHelper;
import io.github.natswarchuan.module.storage.helper.StorageValidationHelper;
import io.github.natswarchuan.module.storage.provider.FileStorageProvider;
import io.github.natswarchuan.module.storage.service.impl.FileStorageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceImplTest {

  @Mock
  private StorageValidationHelper validationHelper;

  @Mock
  private StorageProviderResolverHelper providerResolverHelper;

  @Mock
  private FileStorageProvider mockProvider;

  private FileStorageServiceImpl storageService;

  @BeforeEach
  void setUp() {
    storageService = new FileStorageServiceImpl(validationHelper, providerResolverHelper);
  }

  @Test
  @DisplayName("uploadFile should validate request, resolve provider, and return result")
  void testUploadFile() {
    final FileUploadRequestDto requestDto = FileUploadRequestDto.builder()
        .originalFileName("report.pdf")
        .sizeBytes(1024L)
        .build();

    final FileUploadResultDto mockResult = FileUploadResultDto.builder()
        .fileId("0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
        .storedFileName("report-0192.pdf")
        .build();

    when(providerResolverHelper.resolveActiveProvider()).thenReturn(mockProvider);
    when(mockProvider.upload(requestDto)).thenReturn(mockResult);

    final FileUploadResultDto result = storageService.uploadFile(requestDto);

    verify(validationHelper).validateUploadRequest(requestDto);
    verify(providerResolverHelper).resolveActiveProvider();
    verify(mockProvider).upload(requestDto);
    assertThat(result).isSameAs(mockResult);
  }

  @Test
  @DisplayName("downloadFile should resolve provider and retrieve file download container")
  void testDownloadFile() {
    final FileDownloadDto mockDownload = FileDownloadDto.builder()
        .fileId("0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
        .fileName("report.pdf")
        .build();

    when(providerResolverHelper.resolveActiveProvider()).thenReturn(mockProvider);
    when(mockProvider.download("0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")).thenReturn(mockDownload);

    final FileDownloadDto result = storageService.downloadFile("0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a");

    verify(mockProvider).download("0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a");
    assertThat(result).isSameAs(mockDownload);
  }

  @Test
  @DisplayName("deleteFile should delegate to provider")
  void testDeleteFile() {
    final FileDeleteResultDto mockDelete = FileDeleteResultDto.builder()
        .fileIdentifier("file-123")
        .deleted(true)
        .build();

    when(providerResolverHelper.resolveActiveProvider()).thenReturn(mockProvider);
    when(mockProvider.delete("file-123")).thenReturn(mockDelete);

    final FileDeleteResultDto result = storageService.deleteFile("file-123");

    verify(mockProvider).delete("file-123");
    assertThat(result.isDeleted()).isTrue();
  }

  @Test
  @DisplayName("fileExists should delegate to provider")
  void testFileExists() {
    when(providerResolverHelper.resolveActiveProvider()).thenReturn(mockProvider);
    when(mockProvider.exists("file-123")).thenReturn(true);

    final boolean exists = storageService.fileExists("file-123");

    verify(mockProvider).exists("file-123");
    assertThat(exists).isTrue();
  }

  @Test
  @DisplayName("getFileMetadata should delegate to provider")
  void testGetFileMetadata() {
    final FileMetadataDto mockMeta = FileMetadataDto.builder()
        .fileId("file-123")
        .sizeBytes(2048L)
        .build();

    when(providerResolverHelper.resolveActiveProvider()).thenReturn(mockProvider);
    when(mockProvider.getMetadata("file-123")).thenReturn(mockMeta);

    final FileMetadataDto result = storageService.getFileMetadata("file-123");

    verify(mockProvider).getMetadata("file-123");
    assertThat(result).isSameAs(mockMeta);
  }

  @Test
  @DisplayName("generatePresignedUrl should delegate to provider")
  void testGeneratePresignedUrl() {
    final PresignedUrlRequestDto req = PresignedUrlRequestDto.builder()
        .fileIdentifier("file-123")
        .build();
    final PresignedUrlResponseDto res = PresignedUrlResponseDto.builder()
        .presignedUrl("https://storage/file-123")
        .build();

    when(providerResolverHelper.resolveActiveProvider()).thenReturn(mockProvider);
    when(mockProvider.generatePresignedUrl(req)).thenReturn(res);

    final PresignedUrlResponseDto result = storageService.generatePresignedUrl(req);

    verify(mockProvider).generatePresignedUrl(req);
    assertThat(result).isSameAs(res);
  }
}

