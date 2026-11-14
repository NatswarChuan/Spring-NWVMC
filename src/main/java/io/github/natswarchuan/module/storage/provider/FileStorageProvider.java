package io.github.natswarchuan.module.storage.provider;

import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;

/**
 * Enterprise Service Provider Interface (SPI) for pluggable file storage backends.
 *
 * <p>Standardizes file persistence, streaming download, deletion, metadata querying,
 * and presigned URL generation across Local Disk, Amazon S3, and Google Cloud Storage.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
public interface FileStorageProvider {

  /**
   * Returns the unique provider type identifier (LOCAL, S3, GCS).
   *
   * @return provider type string
   */
  String getProviderType();

  /**
   * Persists an inbound file payload into the underlying storage medium.
   *
   * @param requestDto file upload request descriptor
   * @return persistent upload outcome DTO
   */
  FileUploadResultDto upload(FileUploadRequestDto requestDto);

  /**
   * Retrieves a file binary stream and associated metadata for downloading.
   *
   * @param fileIdentifier unique file identifier or storage path
   * @return file download container DTO
   */
  FileDownloadDto download(String fileIdentifier);

  /**
   * Deletes a file from the underlying storage medium.
   *
   * @param fileIdentifier unique file identifier or storage path
   * @return file deletion outcome DTO
   */
  FileDeleteResultDto delete(String fileIdentifier);

  /**
   * Checks whether a file exists in the storage provider.
   *
   * @param fileIdentifier unique file identifier or storage path
   * @return true if the file exists, false otherwise
   */
  boolean exists(String fileIdentifier);

  /**
   * Retrieves file metadata without downloading the binary content.
   *
   * @param fileIdentifier unique file identifier or storage path
   * @return file metadata descriptor DTO
   */
  FileMetadataDto getMetadata(String fileIdentifier);

  /**
   * Generates a temporary presigned URL for direct client upload or download.
   *
   * @param requestDto presigned URL request descriptor
   * @return presigned URL response DTO
   */
  PresignedUrlResponseDto generatePresignedUrl(PresignedUrlRequestDto requestDto);
}

