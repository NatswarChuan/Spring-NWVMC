package io.github.natswarchuan.module.storage.controller;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.MultipartFileReflectionUtil;
import io.github.natswarchuan.common.util.ResponsePayloadWriterUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoDelete;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoVariable;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.BaseBusinessException;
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
import io.github.natswarchuan.module.storage.util.FileStorageControllerGuardUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise REST Controller acting as pure coordinator for multi-provider file storage operations.
 *
 * <p>Exposes upload, streaming download, metadata querying, deletion, and presigned URL endpoints
 * with comprehensive OpenAPI 3.0 documentation. Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@AutoRestController(path = "/api/v1/storage")
@Tag(name = StorageConstant.OPENAPI_TAG_STORAGE, description = StorageConstant.OPENAPI_TAG_STORAGE_DESC)
public class FileStorageController {

  private final FileStorageService storageService;
  private final ControllerToApiProperties frameworkProperties;

  /** Backward-compatible constructor for unit tests without runtime security binding. */
  public FileStorageController(final FileStorageService storageService) {
    this(storageService, null);
  }

  /** Primary DI constructor enforcing authentication and configured upload byte caps. */
  public FileStorageController(
      final FileStorageService storageService,
      final ControllerToApiProperties frameworkProperties) {
    this.storageService = storageService;
    this.frameworkProperties = frameworkProperties;
  }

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
      @AutoParam(name = "folder", required = false) final String folder) {
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
    if (Objects.isNull(file)) {
      throw new StorageException(CommonConstant.STR_UPLOAD_FILE, CommonConstant.STR_UNKNOWN, CommonConstant.STR_UPLOADED_FILE_PAYLOAD_CANNOT_BE_NULL);
    }
    try {
      final long size = extractFileSize(file);
      FileStorageControllerGuardUtil.assertPreUploadSizeWithinLimit(this.frameworkProperties, size);
      final byte[] bytes = extractFileBytes(file);
      final String originalFilename = extractOriginalFilename(file);
      final String contentType = extractContentType(file);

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
        httpResponse.setStatus(StandardHttpStatus.CREATED.value());
      }
      return ApiResponse.success(result);
    } catch (final BaseBusinessException businessEx) {
      throw businessEx;
    } catch (final Exception ex) {
      final String filename = extractOriginalFilename(file);
      log.error(StorageConstant.LOG_UNEXPECTED_STORAGE_FAILURE, filename, ex);
      throw new StorageException(
          CommonConstant.STR_UPLOAD_FILE, filename, ErrorConstant.MSG_INTERNAL_SERVER);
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
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
    final FileDownloadDto dto = storageService.downloadFile(fileId);
    if (Objects.nonNull(dto)) {
      if (Objects.nonNull(dto.getFileName())) {
        dto.setFileName(ResponsePayloadWriterUtil.sanitizeDispositionFilename(dto.getFileName()));
      }
    }
    return dto;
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
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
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
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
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
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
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
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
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
    return MultipartFileReflectionUtil.readBytes(file);
  }

  /**
   * Extracts original filename from file object via cached reflection.
   *
   * @param file file object
   * @return original filename or default
   */
  public String extractOriginalFilename(final Object file) {
    final String name = MultipartFileReflectionUtil.resolveOriginalFilename(file);
    if (name.isEmpty()) {
      return CommonConstant.STR_UPLOADED_FILE;
    }
    return name;
  }

  /**
   * Extracts MIME content type from file object via cached reflection.
   *
   * @param file file object
   * @return content type string
   */
  public String extractContentType(final Object file) {
    return MultipartFileReflectionUtil.resolveContentType(file);
  }

  /**
   * Extracts file size in bytes from file object via cached reflection.
   *
   * @param file file object
   * @return size in bytes
   */
  public long extractFileSize(final Object file) {
    return MultipartFileReflectionUtil.resolveSize(file);
  }
}
