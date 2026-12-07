package io.github.natswarchuan.module.storage.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StoragePayloadLimitExceededException;
import io.github.natswarchuan.module.storage.service.FileStorageService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class FileStorageControllerTest {

  @Mock
  private FileStorageService storageService;

  private FileStorageController controller;

  @BeforeEach
  void setUp() {
    controller = new FileStorageController(storageService);
  }

  @Test
  @DisplayName("uploadFile should delegate to storageService and return ApiResponse")
  void testUploadFile() {
    final MockMultipartFile file = new MockMultipartFile(
        "file",
        "avatar.png",
        "image/png",
        "fake-image-bytes".getBytes(StandardCharsets.UTF_8)
    );

    final FileUploadResultDto mockResult = FileUploadResultDto.builder()
        .fileId("0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
        .originalFileName("avatar.png")
        .build();

    when(storageService.uploadFile(any(FileUploadRequestDto.class))).thenReturn(mockResult);

    final ApiResponse<FileUploadResultDto> response = controller.uploadFile(file, "avatars");

    assertThat(response).isNotNull();
    assertThat(response.getData().getFileId()).isEqualTo("0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a");
  }

  @Test
  @DisplayName("downloadFile should return binary FileDownloadDto")
  void testDownloadFile() {
    final byte[] content = "Hello Stream".getBytes(StandardCharsets.UTF_8);
    final FileDownloadDto downloadDto = FileDownloadDto.builder()
        .fileId("file-123")
        .fileName("hello.txt")
        .contentType("text/plain")
        .contentLength(content.length)
        .etag("sha-123")
        .contentBytes(content)
        .build();

    when(storageService.downloadFile("file-123")).thenReturn(downloadDto);

    final FileDownloadDto response = controller.downloadFile("file-123");

    assertThat(response).isNotNull();
    assertThat(response.getFileName()).isEqualTo("hello.txt");
    assertThat(response.getContentType()).isEqualTo("text/plain");
    assertThat(response.getContentBytes()).isEqualTo(content);
  }

  @Test
  @DisplayName("getFileMetadata should return metadata in ApiResponse")
  void testGetFileMetadata() {
    final FileMetadataDto metadata = FileMetadataDto.builder()
        .fileId("file-123")
        .fileName("doc.pdf")
        .sizeBytes(4096L)
        .build();

    when(storageService.getFileMetadata("file-123")).thenReturn(metadata);

    final ApiResponse<FileMetadataDto> response = controller.getFileMetadata("file-123");

    assertThat(response).isNotNull();
    assertThat(response.getData().getFileName()).isEqualTo("doc.pdf");
  }

  @Test
  @DisplayName("deleteFile should return deletion result in ApiResponse")
  void testDeleteFile() {
    final FileDeleteResultDto deleteResult = FileDeleteResultDto.builder()
        .fileIdentifier("file-123")
        .deleted(true)
        .build();

    when(storageService.deleteFile("file-123")).thenReturn(deleteResult);

    final ApiResponse<FileDeleteResultDto> response = controller.deleteFile("file-123");

    assertThat(response).isNotNull();
    assertThat(response.getData().isDeleted()).isTrue();
  }

  @Test
  @DisplayName("generatePresignedUrl should return presigned URL descriptor in ApiResponse")
  void testGeneratePresignedUrl() {
    final PresignedUrlRequestDto requestDto = PresignedUrlRequestDto.builder()
        .fileIdentifier("file-123")
        .httpMethod("GET")
        .build();
    final PresignedUrlResponseDto responseDto = PresignedUrlResponseDto.builder()
        .presignedUrl("https://storage/file-123?sig=abc")
        .build();

    when(storageService.generatePresignedUrl(requestDto)).thenReturn(responseDto);

    final ApiResponse<PresignedUrlResponseDto> response = controller.generatePresignedUrl(requestDto);

    assertThat(response).isNotNull();
    assertThat(response.getData().getPresignedUrl()).contains("sig=abc");
  }

  @Test
  @DisplayName("fileExists should return existence boolean in ApiResponse")
  void testFileExists() {
    when(storageService.fileExists("file-123")).thenReturn(true);

    final ApiResponse<Boolean> response = controller.fileExists("file-123");

    assertThat(response).isNotNull();
    assertThat(response.getData()).isTrue();
  }

  @Test
  @DisplayName("uploadFile rethrows 413 business exception directly and masks unexpected error details")
  void uploadFile_PreservesBusinessExceptionAndMasksUnexpectedFailure() {
    final MockMultipartFile file = new MockMultipartFile(
        "file",
        "huge.zip",
        "application/zip",
        "payload".getBytes(StandardCharsets.UTF_8)
    );
    when(storageService.uploadFile(any(FileUploadRequestDto.class)))
        .thenThrow(new StoragePayloadLimitExceededException(99_999_999L, 52_428_800L));

    assertThatThrownBy(() -> controller.uploadFile(file, "uploads"))
        .isInstanceOf(StoragePayloadLimitExceededException.class)
        .extracting("httpStatus")
        .isEqualTo(StandardHttpStatus.PAYLOAD_TOO_LARGE);

    when(storageService.uploadFile(any(FileUploadRequestDto.class)))
        .thenThrow(new IllegalStateException("secret-s3-key-leaked"));

    assertThatThrownBy(() -> controller.uploadFile(file, "uploads"))
        .isInstanceOf(StorageException.class)
        .satisfies(ex -> {
          final StorageException storageEx = (StorageException) ex;
          assertThat(storageEx.getMessageArgs()).doesNotContain("secret-s3-key-leaked");
          assertThat(storageEx.getMessageArgs()).contains(ErrorConstant.MSG_INTERNAL_SERVER);
        });
  }
}
