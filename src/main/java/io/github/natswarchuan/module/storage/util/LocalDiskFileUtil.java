package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Pure stateless NIO file system path resolution, lookup, and payload byte utility for local
 * disk storage operations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class LocalDiskFileUtil {

  private LocalDiskFileUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves the relative storage path combining subfolder and stored file name. */
  public static String resolveStorageRelativePath(final String subFolder, final String storedFileName) {
    if (subFolder.isEmpty()) {
      return storedFileName;
    }
    return subFolder + CommonConstant.SLASH_SEPARATOR + storedFileName;
  }
  /** Resolves effective presigned URL TTL in seconds clamped within {@code [1, 3600]}. */
  public static long resolveEffectiveTtlSeconds(final long requestedSeconds) {
    if (requestedSeconds <= CommonConstant.ZERO_LONG) {
      return StorageConstant.DEFAULT_PRESIGNED_TTL_SECONDS;
    }
    if (requestedSeconds > StorageConstant.MAX_PRESIGNED_TTL_SECONDS) {
      return StorageConstant.MAX_PRESIGNED_TTL_SECONDS;
    }
    return requestedSeconds;
  }
  /** Resolves and allowlists HTTP verb for presigned URLs ({@code GET} and {@code PUT} only). */
  public static String resolveEffectiveHttpMethod(final String requestedMethod) {
    if (Objects.isNull(requestedMethod)) {
      return CommonConstant.HTTP_METHOD_GET;
    }
    final String normalized = requestedMethod.trim().toUpperCase(java.util.Locale.ROOT);
    if (normalized.isEmpty()) {
      return CommonConstant.HTTP_METHOD_GET;
    }
    if (!StorageConstant.ALLOWED_PRESIGNED_METHODS.contains(normalized)) {
      throw new StorageException(CommonConstant.STR_GENERATE_PRESIGNED_URL, normalized, StorageConstant.ERR_STORAGE_CONFIG_INVALID);
    }
    return normalized;
  }
  /** Resolves normalized absolute base directory configured in storage properties. */
  public static Path resolveBaseDirectory(final FileStorageProperties properties) {
    return Paths.get(properties.getLocal().getBaseDir()).toAbsolutePath().normalize();
  }
  /** Ensures target directory exists, creating parent hierarchy when absent. */
  public static void ensureDirectoryExists(final Path dir) {
    if (Files.exists(dir)) {
      return;
    }
    try {
      Files.createDirectories(dir);
    } catch (final IOException ex) {
      throw new StorageException(
          CommonConstant.STR_ENSURE_DIRECTORY_EXISTS, dir.toString(), ex.getMessage());
    }
  }

  /**
   * Reads raw bytes from upload request descriptor enforcing an upper byte limit to prevent OOM.
   *
   * @param requestDto upload request
   * @return byte array within configured limit
   */
  public static byte[] resolveFileBytes(final FileUploadRequestDto requestDto) {
    return resolveFileBytes(requestDto, StorageConstant.DEFAULT_MAX_FILE_SIZE_BYTES);
  }

  /** Reads raw bytes from upload request descriptor bounded to {@code maxFileSizeBytes}. */
  public static byte[] resolveFileBytes(
      final FileUploadRequestDto requestDto, final long maxFileSizeBytes) {
    if (Objects.nonNull(requestDto.getContentBytes())) {
      assertWithinSizeLimit(requestDto.getContentBytes().length, maxFileSizeBytes, requestDto.getOriginalFileName());
      return requestDto.getContentBytes();
    }
    if (Objects.isNull(requestDto.getContentStream())) {
      return new byte[CommonConstant.ZERO];
    }
    return readBoundedStreamBytes(
        requestDto.getContentStream(), maxFileSizeBytes, requestDto.getOriginalFileName());
  }

  /** Reads stream bytes up to {@code maxFileSizeBytes + 1}, failing fast on overflow. */
  public static byte[] readBoundedStreamBytes(
      final InputStream stream, final long maxFileSizeBytes, final String fileName) {
    try (final InputStream managed = stream;
        final java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream()) {
      final byte[] chunk = new byte[StorageConstant.STREAM_BUFFER_SIZE];
      long total = CommonConstant.ZERO_LONG;
      int read = managed.read(chunk);
      while (read != -1) {
        total = total + read;
        assertWithinSizeLimit(total, maxFileSizeBytes, fileName);
        buffer.write(chunk, CommonConstant.ZERO, read);
        read = managed.read(chunk);
      }
      return buffer.toByteArray();
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final IOException ex) {
      throw new StorageException(CommonConstant.STR_RESOLVE_FILE_BYTES, fileName, ex.getMessage());
    }
  }

  /** Rejects byte counts exceeding configured maximum upload size. */
  public static void assertWithinSizeLimit(
      final long observedBytes, final long maxFileSizeBytes, final String fileName) {
    if (observedBytes > maxFileSizeBytes) {
      throw new StorageException(
          StorageConstant.ERR_STORAGE_PAYLOAD_TOO_LARGE,
          fileName,
          StorageConstant.ERR_STORAGE_PAYLOAD_TOO_LARGE);
    }
  }

  /**
   * Locates a file on disk matching the given identifier or stored prefix.
   *
   * @param baseDir base storage directory
   * @param identifier unique file identifier or prefix
   * @return matching {@link Path} or {@code null} if absent
   */
  public static Path findFileByIdentifier(final Path baseDir, final String identifier) {
    if (Objects.isNull(baseDir)) {
      return null;
    }
    if (Objects.isNull(identifier)) {
      return null;
    }
    if (identifier.isBlank()) {
      return null;
    }
    if (!Files.exists(baseDir)) {
      return null;
    }
    final Path normalizedBase = baseDir.toAbsolutePath().normalize();
    try (final Stream<Path> stream = Files.walk(normalizedBase, CommonConstant.FIVE)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(candidate -> isPathConfinedWithinBase(normalizedBase, candidate))
          .filter(candidate -> matchesFileIdentifier(candidate, identifier))
          .findFirst()
          .orElse(null);
    } catch (final IOException ex) {
      return null;
    }
  }

  /**
   * Ensures a discovered file path resides strictly inside {@code normalizedBase} and rejects
   * symbolic links pointing outside base storage.
   *
   * @param normalizedBase canonical base storage directory
   * @param candidatePath candidate file path
   * @return {@code true} if strictly confined regular file
   */
  public static boolean isPathConfinedWithinBase(
      final Path normalizedBase, final Path candidatePath) {
    final Path normalizedCandidate = candidatePath.toAbsolutePath().normalize();
    if (!normalizedCandidate.startsWith(normalizedBase)) {
      return false;
    }
    if (Files.isSymbolicLink(candidatePath)) {
      return false;
    }
    try {
      return candidatePath.toRealPath().startsWith(normalizedBase.toRealPath());
    } catch (final IOException ex) {
      return false;
    }
  }

  /**
   * Checks whether candidate file name matches the exact stored file name or exact {@code
   * fileId_} prefix (never loose substring matching).
   *
   * @param candidatePath file path on disk
   * @param identifier target file identifier
   * @return {@code true} when exact file name or {@code identifier + "_"} prefix matches
   */
  public static boolean matchesFileIdentifier(
      final Path candidatePath, final String identifier) {
    final String fileName = candidatePath.getFileName().toString();
    if (Objects.equals(fileName, identifier)) {
      return true;
    }
    return fileName.startsWith(identifier + CommonConstant.UNDERSCORE_SEPARATOR);
  }

  /**
   * Strips the UUIDv7 prefix from stored file name to restore original name.
   *
   * @param storedFileName stored name with UUID prefix
   * @return original file name
   */
  public static String stripFileIdPrefix(final String storedFileName) {
    if (Objects.isNull(storedFileName)) {
      return CommonConstant.EMPTY_STRING;
    }
    final int underscoreIndex = storedFileName.indexOf(CommonConstant.UNDERSCORE_SEPARATOR);
    if (underscoreIndex < CommonConstant.ZERO) {
      return storedFileName;
    }
    if (underscoreIndex + CommonConstant.ONE >= storedFileName.length()) {
      return storedFileName;
    }
    return storedFileName.substring(underscoreIndex + CommonConstant.ONE);
  }

  /** Builds a non-deleted result descriptor when target file does not exist. */
  public static FileDeleteResultDto buildNotDeletedResult(final String fileIdentifier) {
    return FileDeleteResultDto.builder()
        .fileIdentifier(fileIdentifier)
        .deleted(false)
        .provider(StorageConstant.PROVIDER_LOCAL)
        .build();
  }

  /** Builds a cryptographically signed HMAC-SHA256 local presigned download URL response. */
  public static io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto
      buildLocalPresignedResponse(
          final io.github.natswarchuan.module.storage.dto.LocalPresignedRequestDto req) {
    final long ttl = resolveEffectiveTtlSeconds(req.getRequestedTtlSeconds());
    final String method = resolveEffectiveHttpMethod(req.getRequestedMethod());
    final String secret = LocalStorageSignatureUtil.requireValidSigningSecret(req.getProperties());
    final long expiresEpoch = java.time.Instant.now().getEpochSecond() + ttl;
    String tenant = CommonConstant.EMPTY_STRING;
    if (io.github.natswarchuan.module.security.context.TenantContextHolder.isTenantBound()) {
      tenant = io.github.natswarchuan.module.security.context.TenantContextHolder.getTenantId();
    }
    final String sig =
        LocalStorageSignatureUtil.computeSignature(
            secret,
            LocalStorageSignatureUtil.buildCanonicalPayload(
                tenant, req.getFileIdentifier(), expiresEpoch));
    final String prefix = req.getProperties().getLocal().getSignedDownloadPath();
    final String url =
        prefix
            + req.getFileIdentifier()
            + CommonConstant.STR_SYMBOL_20
            + StorageConstant.PARAM_EXPIRES
            + CommonConstant.STR_SYMBOL_18
            + expiresEpoch
            + CommonConstant.STR_SYMBOL_19
            + StorageConstant.PARAM_SIG
            + CommonConstant.STR_SYMBOL_18
            + sig;
    return io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto.builder()
        .presignedUrl(url)
        .fileIdentifier(req.getFileIdentifier())
        .httpMethod(method)
        .expiresAt(java.time.LocalDateTime.ofInstant(
            java.time.Instant.ofEpochSecond(expiresEpoch), java.time.ZoneOffset.UTC))
        .expirationSeconds(ttl)
        .build();
  }

  /** Computes forward-slash-normalized relative path inside base directory. */
  public static String toNormalizedRelativePath(final Path baseDir, final Path filePath) {
    return baseDir
        .relativize(filePath)
        .toString()
        .replace(CommonConstant.CHAR_BACKSLASH, CommonConstant.SLASH_CHAR);
  }
}

