package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.MultipartFileReflectionUtil;
import io.github.natswarchuan.common.util.ResponsePayloadWriterUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import java.util.Objects;

/**
 * Helper handling multipart payload extraction, immutable download descriptor sanitization, and
 * HTTP response status adjustment for {@link
 * io.github.natswarchuan.module.storage.controller.FileStorageController}.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@AutoComponent
public final class FileStorageRequestHelper {

  /** Builds a {@link FileUploadRequestDto} validating extension pre-read and bounding bytes. */
  public FileUploadRequestDto buildUploadRequest(
      final Object file, final long sizeBytes, final String folder) throws Exception {
    return buildUploadRequest(file, folder, null);
  }

  /** Builds a {@link FileUploadRequestDto} honoring storage limits before reading bytes. */
  public FileUploadRequestDto buildUploadRequest(
      final Object file,
      final String folder,
      final io.github.natswarchuan.config.properties.FileStorageProperties storageProperties)
      throws Exception {
    final String filename = extractOriginalFilename(file);
    io.github.natswarchuan.module.storage.util.FileStorageUploadGuardUtil
        .assertExtensionAllowedBeforeRead(filename, storageProperties);
    long maxBytes =
        io.github.natswarchuan.module.storage.constant.StorageConstant.DEFAULT_MAX_FILE_SIZE_BYTES;
    if (Objects.nonNull(storageProperties)) {
      maxBytes = storageProperties.getMaxFileSize();
    }
    final byte[] boundedBytes =
        io.github.natswarchuan.module.storage.util.FileStorageUploadGuardUtil
            .readBoundedUploadBytes(file, maxBytes, filename);
    return FileUploadRequestDto.builder()
        .originalFileName(filename)
        .contentType(MultipartFileReflectionUtil.resolveContentType(file))
        .sizeBytes(boundedBytes.length)
        .folderPath(folder)
        .contentBytes(boundedBytes)
        .build();
  }

  /** Marks active dynamic HTTP response with status {@code 201 Created} when bound. */
  public void markCreatedStatusIfBound() {
    final DynamicHttpResponse httpResponse = SpringRuntimeBridge.getCurrentHttpResponse();
    if (Objects.nonNull(httpResponse)) {
      httpResponse.setStatus(StandardHttpStatus.CREATED.value());
    }
  }

  /** Produces a download DTO copy with sanitized {@code Content-Disposition} filename. */
  public FileDownloadDto sanitizeDownloadDescriptor(final FileDownloadDto dto) {
    if (Objects.isNull(dto)) {
      return null;
    }
    if (Objects.isNull(dto.getFileName())) {
      return dto;
    }
    final String safeName = ResponsePayloadWriterUtil.sanitizeDispositionFilename(dto.getFileName());
    return dto.toBuilder().fileName(safeName).build();
  }

  /** Reflectively extracts binary bytes from multipart file object or raw {@code byte[]}. */
  public byte[] extractFileBytes(final Object file) throws Exception {
    if (file instanceof byte[] byteArray) {
      return byteArray;
    }
    return MultipartFileReflectionUtil.readBytes(file);
  }

  /** Extracts original filename from file object via cached reflection with safe fallback. */
  public String extractOriginalFilename(final Object file) {
    final String name = MultipartFileReflectionUtil.resolveOriginalFilename(file);
    if (name.isEmpty()) {
      return CommonConstant.STR_UPLOADED_FILE;
    }
    return name;
  }

  /** Extracts file size in bytes from file object via cached reflection. */
  public long extractFileSize(final Object file) {
    return MultipartFileReflectionUtil.resolveSize(file);
  }
}
