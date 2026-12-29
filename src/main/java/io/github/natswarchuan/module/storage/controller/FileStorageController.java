package io.github.natswarchuan.module.storage.controller;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoDelete;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoVariable;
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
import io.github.natswarchuan.module.storage.helper.FileStorageRequestHelper;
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
 * Pure coordinator REST controller delegating multi-provider file storage operations to {@link
 * FileStorageService} and {@link FileStorageRequestHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@AutoRestController(path = "/api/v1/storage")
@Tag(name = StorageConstant.OPENAPI_TAG_STORAGE, description = StorageConstant.OPENAPI_TAG_STORAGE_DESC)
public class FileStorageController {

  private final FileStorageService storageService;
  private final ControllerToApiProperties frameworkProperties;
  private final FileStorageRequestHelper requestHelper;
  private final io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper
      metricsHelper;

  /** Backward-compatible constructor for unit tests without properties or helper injection. */
  public FileStorageController(final FileStorageService storageService) {
    this(storageService, null, new FileStorageRequestHelper());
  }

  /** Backward-compatible constructor without request helper or metrics injection. */
  public FileStorageController(
      final FileStorageService storageService,
      final ControllerToApiProperties frameworkProperties) {
    this(storageService, frameworkProperties, new FileStorageRequestHelper(), null);
  }

  /** Backward-compatible constructor without optional feature metrics helper. */
  public FileStorageController(
      final FileStorageService storageService,
      final ControllerToApiProperties frameworkProperties,
      final FileStorageRequestHelper requestHelper) {
    this(storageService, frameworkProperties, requestHelper, null);
  }

  /** Primary DI constructor enforcing authentication, size limits, SRP, and optional metrics. */
  public FileStorageController(
      final FileStorageService storageService,
      final ControllerToApiProperties frameworkProperties,
      final FileStorageRequestHelper requestHelper,
      final io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper
          metricsHelper) {
    this.storageService = storageService;
    this.frameworkProperties = frameworkProperties;
    this.requestHelper = requestHelper;
    this.metricsHelper = metricsHelper;
  }

  /** Uploads a multipart binary file into the active storage provider. */
  @AutoPost("/upload")
  @Operation(
      summary = StorageConstant.OPENAPI_UPLOAD_SUMMARY,
      description = StorageConstant.OPENAPI_UPLOAD_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_201_CODE,
        description = OpenApiConstant.RESPONSE_201_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_400_CODE,
        description = OpenApiConstant.RESPONSE_400_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_500_CODE,
        description = OpenApiConstant.RESPONSE_500_DESC)
  })
  public ApiResponse<FileUploadResultDto> uploadFile(
      @Parameter(description = StorageConstant.OPENAPI_PARAM_FILE_DESC, required = true)
          @AutoParam(StorageConstant.PARAM_FILE)
          final Object file,
      @Parameter(description = StorageConstant.OPENAPI_PARAM_FOLDER_DESC)
          @AutoParam(name = StorageConstant.PARAM_FOLDER, required = false)
          final String folder) {
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
    if (Objects.isNull(file)) {
      throw new StorageException(
          CommonConstant.STR_UPLOAD_FILE,
          CommonConstant.STR_UNKNOWN,
          CommonConstant.STR_UPLOADED_FILE_PAYLOAD_CANNOT_BE_NULL);
    }
    try {
      final long size = requestHelper.extractFileSize(file);
      FileStorageControllerGuardUtil.assertPreUploadSizeWithinLimit(this.frameworkProperties, size);
      io.github.natswarchuan.config.properties.FileStorageProperties storageProps = null;
      if (Objects.nonNull(this.frameworkProperties)) {
        storageProps = this.frameworkProperties.getStorage();
      }
      final FileUploadRequestDto requestDto =
          requestHelper.buildUploadRequest(file, folder, storageProps);
      final FileUploadResultDto result = storageService.uploadFile(requestDto);
      requestHelper.markCreatedStatusIfBound();
      return ApiResponse.success(result);
    } catch (final BaseBusinessException businessEx) {
      throw businessEx;
    } catch (final Exception ex) {
      final String filename = requestHelper.extractOriginalFilename(file);
      log.error(StorageConstant.LOG_UNEXPECTED_STORAGE_FAILURE, filename, ex);
      throw new StorageException(
          CommonConstant.STR_UPLOAD_FILE, filename, ErrorConstant.MSG_INTERNAL_SERVER);
    }
  }

  /** Downloads a stored binary file by its unique identifier or relative path. */
  @AutoGet("/download/{fileId}")
  @Operation(
      summary = StorageConstant.OPENAPI_DOWNLOAD_SUMMARY,
      description = StorageConstant.OPENAPI_DOWNLOAD_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_404_CODE,
        description = OpenApiConstant.RESPONSE_404_DESC)
  })
  public FileDownloadDto downloadFile(
      @Parameter(description = StorageConstant.OPENAPI_PARAM_FILE_ID_DESC, required = true)
          @AutoVariable(StorageConstant.PARAM_FILE_ID)
          final String fileId) {
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
    return requestHelper.sanitizeDownloadDescriptor(storageService.downloadFile(fileId));
  }

  /** Serves a local object verified via constant-time HMAC-SHA256 signature and UTC expiry. */
  @AutoGet("/signed-download/{fileId}")
  @Operation(
      summary = StorageConstant.OPENAPI_DOWNLOAD_SUMMARY,
      description = StorageConstant.OPENAPI_DOWNLOAD_DESC)
  public FileDownloadDto downloadSignedFile(
      @AutoVariable(StorageConstant.PARAM_FILE_ID) final String fileId,
      @AutoParam(StorageConstant.PARAM_EXPIRES) final long expires,
      @AutoParam(StorageConstant.PARAM_SIG) final String sig) {
    io.github.natswarchuan.config.properties.FileStorageProperties storageProps = null;
    if (Objects.nonNull(this.frameworkProperties)) {
      storageProps = this.frameworkProperties.getStorage();
    }
    String tenantId = CommonConstant.EMPTY_STRING;
    if (io.github.natswarchuan.module.security.context.TenantContextHolder.isTenantBound()) {
      tenantId = io.github.natswarchuan.module.security.context.TenantContextHolder.getTenantId();
    }
    try {
      io.github.natswarchuan.module.storage.util.LocalStorageSignatureUtil.verifyOrThrow(
          storageProps,
          fileId,
          io.github.natswarchuan.module.storage.dto.SignedDownloadCheckDto.builder()
              .tenantId(tenantId)
              .expiresEpochSeconds(expires)
              .signature(sig)
              .build());
      if (Objects.nonNull(this.metricsHelper)) {
        this.metricsHelper.recordSignedStorageVerify(
            io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_ALLOWED);
      }
    } catch (final BaseBusinessException denied) {
      if (Objects.nonNull(this.metricsHelper)) {
        this.metricsHelper.recordSignedStorageVerify(
            io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_DENIED);
      }
      throw denied;
    }
    return requestHelper.sanitizeDownloadDescriptor(storageService.downloadFile(fileId));
  }

  /** Retrieves persistent metadata for a stored file without downloading its binary content. */
  @AutoGet("/metadata/{fileId}")
  @Operation(
      summary = StorageConstant.OPENAPI_METADATA_SUMMARY,
      description = StorageConstant.OPENAPI_METADATA_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_404_CODE,
        description = OpenApiConstant.RESPONSE_404_DESC)
  })
  public ApiResponse<FileMetadataDto> getFileMetadata(
      @Parameter(description = StorageConstant.OPENAPI_PARAM_FILE_ID_DESC, required = true)
          @AutoVariable(StorageConstant.PARAM_FILE_ID)
          final String fileId) {
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
    return ApiResponse.success(storageService.getFileMetadata(fileId));
  }

  /** Deletes a stored file by its identifier. */
  @AutoDelete("/{fileId}")
  @Operation(
      summary = StorageConstant.OPENAPI_DELETE_SUMMARY,
      description = StorageConstant.OPENAPI_DELETE_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC)
  })
  public ApiResponse<FileDeleteResultDto> deleteFile(
      @Parameter(description = StorageConstant.OPENAPI_PARAM_FILE_ID_DESC, required = true)
          @AutoVariable(StorageConstant.PARAM_FILE_ID)
          final String fileId) {
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
    return ApiResponse.success(storageService.deleteFile(fileId));
  }

  /** Generates a temporary presigned URL for direct client upload or download. */
  @AutoPost("/presigned-url")
  @Operation(
      summary = StorageConstant.OPENAPI_PRESIGNED_SUMMARY,
      description = StorageConstant.OPENAPI_PRESIGNED_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_400_CODE,
        description = OpenApiConstant.RESPONSE_400_DESC)
  })
  public ApiResponse<PresignedUrlResponseDto> generatePresignedUrl(
      @Valid @AutoBody final PresignedUrlRequestDto requestDto) {
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
    return ApiResponse.success(storageService.generatePresignedUrl(requestDto));
  }

  /** Checks whether a file exists in the active storage medium. */
  @AutoGet("/exists/{fileId}")
  @Operation(
      summary = StorageConstant.OPENAPI_EXISTS_SUMMARY,
      description = StorageConstant.OPENAPI_EXISTS_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC)
  })
  public ApiResponse<Boolean> fileExists(
      @Parameter(description = StorageConstant.OPENAPI_PARAM_FILE_ID_DESC, required = true)
          @AutoVariable(StorageConstant.PARAM_FILE_ID)
          final String fileId) {
    FileStorageControllerGuardUtil.assertAuthenticatedIfSecurityEnabled(this.frameworkProperties);
    return ApiResponse.success(storageService.fileExists(fileId));
  }
}
