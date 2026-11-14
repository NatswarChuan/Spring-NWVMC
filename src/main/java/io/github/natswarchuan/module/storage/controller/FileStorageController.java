package io.github.natswarchuan.module.storage.controller;

import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoDelete;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoVariable;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise REST Controller acting as pure coordinator for multi-provider file storage operations.
 *
 * <p>Exposes upload, streaming download, metadata querying, deletion, and presigned URL endpoints
 * with comprehensive OpenAPI 3.0 documentation. Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@AutoRestController(path = "/api/v1/storage")
@RequiredArgsConstructor
@Tag(name = StorageConstant.OPENAPI_TAG_STORAGE, description = StorageConstant.OPENAPI_TAG_STORAGE_DESC)
public class FileStorageController {

  private final FileStorageService storageService;

  /**
   * Uploads a multipart binary file into the active storage provider.
   *
   * @param file inbound multipart file payload
   * @param folder optional sub-folder or partition path
   * @return API response encapsulating upload outcome descriptor
   */
  @AutoPost("/upload")
  @Operation(
      summary = "Upload binary file",
      description = "Uploads a multipart file to the configured storage medium (Local, AWS S3, or GCS)"
  )
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "File uploaded successfully"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid file or extension"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "413", description = "File size exceeds allowable limit"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", description = "Storage backend failure")
  })
  public ApiResponse<FileUploadResultDto> uploadFile(
      @Parameter(description = "Multipart binary file to persist", required = true)
      @AutoParam("file") final Object file,
      @Parameter(description = "Optional sub-folder or category partition")
      @AutoParam(name = "folder") final String folder) {
    if (Objects.isNull(file)) {
      throw new StorageException("uploadFile", "unknown", "Uploaded file payload cannot be null");
    }
    try {
      final byte[] bytes = extractFileBytes(file);
      final String originalFilename = extractOriginalFilename(file);
      final String contentType = extractContentType(file);
      final long size = extractFileSize(file);

      final FileUploadRequestDto requestDto = FileUploadRequestDto.builder()
          .originalFileName(originalFilename)
          .contentType(contentType)
          .sizeBytes(size)
          .folderPath(folder)
          .contentBytes(bytes)
          .build();

      final FileUploadResultDto result = storageService.uploadFile(requestDto);
      final DynamicHttpResponse httpResponse = SpringRuntimeBridge.getCurrentHttpResponse();
      if (Objects.nonNull(httpResponse)) {
        httpResponse.setStatus(201);
      }
      return ApiResponse.success(result);
    } catch (final Exception ex) {
      throw new StorageException("uploadFile", extractOriginalFilename(file), ex.getMessage());
    }
  }

  /**
   * Downloads a stored binary file by its unique identifier or relative path.
   *
   * @param fileId unique file identifier or stored name
   * @return downloaded file descriptor
   */
  @AutoGet("/download/{fileId}")
  @Operation(
      summary = "Download stored file",
      description = "Retrieves stored file content with appropriate Content-Disposition and MIME headers"
  )
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "File downloaded successfully"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "File not found")
  })
  public FileDownloadDto downloadFile(
      @Parameter(description = "Unique file identifier or relative storage path", required = true)
      @AutoVariable("fileId") final String fileId) {
    return storageService.downloadFile(fileId);
  }

  /**
   * Retrieves persistent metadata for a stored file without downloading its binary content.
   *
   * @param fileId unique file identifier
   * @return API response encapsulating file metadata
   */
  @AutoGet("/metadata/{fileId}")
  @Operation(
      summary = "Get file metadata",
      description = "Retrieves size, MIME type, checksum, and timestamps for a stored file"
  )
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "File metadata retrieved"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "File not found")
  })
  public ApiResponse<FileMetadataDto> getFileMetadata(
      @Parameter(description = "Unique file identifier", required = true)
      @AutoVariable("fileId") final String fileId) {
    final FileMetadataDto metadata = storageService.getFileMetadata(fileId);
    return ApiResponse.success(metadata);
  }

  /**
   * Deletes a stored file by its identifier.
   *
   * @param fileId unique file identifier
   * @return API response encapsulating deletion outcome
   */
  @AutoDelete("/{fileId}")
  @Operation(
      summary = "Delete stored file",
      description = "Permanently deletes a file from the active storage medium"
  )
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "File deletion outcome")
  })
  public ApiResponse<FileDeleteResultDto> deleteFile(
      @Parameter(description = "Unique file identifier", required = true)
      @AutoVariable("fileId") final String fileId) {
    final FileDeleteResultDto deleteResult = storageService.deleteFile(fileId);
    return ApiResponse.success(deleteResult);
  }

  /**
   * Generates a temporary presigned URL for direct client upload or download.
   *
   * @param requestDto presigned URL request parameters
   * @return API response encapsulating presigned URL response descriptor
   */
  @AutoPost("/presigned-url")
  @Operation(
      summary = "Generate presigned access URL",
      description = "Generates a temporary signed URL for direct GET download or PUT upload"
  )
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Presigned URL generated successfully"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid presigned URL parameters")
  })
  public ApiResponse<PresignedUrlResponseDto> generatePresignedUrl(
      @Valid @AutoBody final PresignedUrlRequestDto requestDto) {
    final PresignedUrlResponseDto responseDto = storageService.generatePresignedUrl(requestDto);
    return ApiResponse.success(responseDto);
  }

  /**
   * Checks whether a file exists in the active storage medium.
   *
   * @param fileId unique file identifier
   * @return API response with existence boolean flag
   */
  @AutoGet("/exists/{fileId}")
  @Operation(
      summary = "Check file existence",
      description = "Verifies whether a file exists in the active storage provider"
  )
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "File existence verified")
  })
  public ApiResponse<Boolean> fileExists(
      @Parameter(description = "Unique file identifier", required = true)
      @AutoVariable("fileId") final String fileId) {
    final boolean exists = storageService.fileExists(fileId);
    return ApiResponse.success(exists);
  }

  /**
   * Reflectively extracts binary bytes from multipart file object.
   *
   * @param file file object
   * @return byte array
   * @throws Exception on reflection failure
   */
  public byte[] extractFileBytes(final Object file) throws Exception {
    if (file instanceof byte[] byteArray) {
      return byteArray;
    }
    final Method getBytesMethod = file.getClass().getMethod("getBytes");
    return (byte[]) getBytesMethod.invoke(file);
  }

  /**
   * Reflectively extracts original filename from file object.
   *
   * @param file file object
   * @return original filename or default
   */
  public String extractOriginalFilename(final Object file) {
    try {
      final Method method = file.getClass().getMethod("getOriginalFilename");
      final Object name = method.invoke(file);
      if (Objects.nonNull(name)) {
        return name.toString();
      }
    } catch (final Exception ignored) {
      // Fallback
    }
    return "uploaded-file";
  }

  /**
   * Reflectively extracts MIME content type from file object.
   *
   * @param file file object
   * @return content type string
   */
  public String extractContentType(final Object file) {
    try {
      final Method method = file.getClass().getMethod("getContentType");
      final Object type = method.invoke(file);
      if (Objects.nonNull(type)) {
        return type.toString();
      }
    } catch (final Exception ignored) {
      // Fallback
    }
    return "application/octet-stream";
  }

  /**
   * Reflectively extracts file size in bytes from file object.
   *
   * @param file file object
   * @return size in bytes
   */
  public long extractFileSize(final Object file) {
    try {
      final Method method = file.getClass().getMethod("getSize");
      final Object size = method.invoke(file);
      if (size instanceof Number num) {
        return num.longValue();
      }
    } catch (final Exception ignored) {
      // Fallback
    }
    return 0L;
  }
}
