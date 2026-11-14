package io.github.natswarchuan.module.storage.service;

import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;

/**
 * Enterprise Service Interface for file upload, retrieval, deletion, and presigned URL operations.
 *
 * <p>Enforces SOLID Dependency Inversion across all consumers, with no direct coupling to underlying vendor SDKs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
public interface FileStorageService {

  /**
   * Persists an inbound file payload into the active storage provider.
   *
   * @param requestDto upload request descriptor containing binary stream and metadata
   * @return persistent upload outcome DTO
   */
  FileUploadResultDto uploadFile(FileUploadRequestDto requestDto);

  /**
   * Retrieves a file binary stream and headers for client download.
   *
   * @param fileIdentifier unique file identifier or relative storage path
   * @return file download container DTO
   */
  FileDownloadDto downloadFile(String fileIdentifier);

  /**
   * Deletes a stored file by identifier.
   *
   * @param fileIdentifier unique file identifier or relative storage path
   * @return file deletion outcome DTO
   */
  FileDeleteResultDto deleteFile(String fileIdentifier);

  /**
   * Checks whether a file exists in the active storage medium.
   *
   * @param fileIdentifier unique file identifier or relative storage path
   * @return true if the file exists, false otherwise
   */
  boolean fileExists(String fileIdentifier);

  /**
   * Retrieves file metadata without loading file content into memory.
   *
   * @param fileIdentifier unique file identifier or relative storage path
   * @return file metadata descriptor DTO
   */
  FileMetadataDto getFileMetadata(String fileIdentifier);

  /**
   * Generates a temporary presigned URL for direct upload or download.
   *
   * @param requestDto presigned URL request descriptor
   * @return presigned URL response DTO
   */
  PresignedUrlResponseDto generatePresignedUrl(PresignedUrlRequestDto requestDto);
}

