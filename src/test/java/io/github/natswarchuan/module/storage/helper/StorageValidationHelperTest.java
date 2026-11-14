package io.github.natswarchuan.module.storage.helper;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StoragePayloadLimitExceededException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StorageValidationHelperTest {

  private FileStorageProperties properties;
  private StoragePathSanitizerHelper pathSanitizerHelper;
  private StorageValidationHelper validationHelper;

  @BeforeEach
  void setUp() {
    properties = new FileStorageProperties();
    pathSanitizerHelper = new StoragePathSanitizerHelper();
    validationHelper = new StorageValidationHelper(properties, pathSanitizerHelper);
  }

  @Test
  @DisplayName("validateUploadRequest should pass for valid size and allowed extension")
  void testValidateUploadRequestSuccess() {
    properties.setMaxFileSize(1024L);
    properties.setAllowedExtensions(List.of("pdf", "png"));

    final FileUploadRequestDto requestDto = FileUploadRequestDto.builder()
        .originalFileName("document.pdf")
        .sizeBytes(500L)
        .build();

    assertThatCode(() -> validationHelper.validateUploadRequest(requestDto)).doesNotThrowAnyException();
  }

  @Test
  @DisplayName("validateUploadRequest should throw when size exceeds maxFileSize")
  void testValidateUploadRequestSizeExceeded() {
    properties.setMaxFileSize(100L);

    final FileUploadRequestDto requestDto = FileUploadRequestDto.builder()
        .originalFileName("document.pdf")
        .sizeBytes(200L)
        .build();

    assertThatThrownBy(() -> validationHelper.validateUploadRequest(requestDto))
        .isInstanceOf(StoragePayloadLimitExceededException.class);
  }

  @Test
  @DisplayName("validateUploadRequest should throw when extension is not allowed")
  void testValidateUploadRequestExtensionRejected() {
    properties.setAllowedExtensions(List.of("pdf", "png"));

    final FileUploadRequestDto requestDto = FileUploadRequestDto.builder()
        .originalFileName("script.exe")
        .sizeBytes(50L)
        .build();

    assertThatThrownBy(() -> validationHelper.validateUploadRequest(requestDto))
        .isInstanceOf(StorageConfigurationException.class);
  }

  @Test
  @DisplayName("validateUploadRequest should throw on null request")
  void testValidateUploadRequestNull() {
    assertThatThrownBy(() -> validationHelper.validateUploadRequest(null))
        .isInstanceOf(StorageConfigurationException.class);
  }
}

