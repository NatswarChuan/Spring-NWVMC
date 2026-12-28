package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.MultipartFileReflectionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StoragePayloadLimitExceededException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless guard checking allowed/blocked file extensions before reading multipart bytes
 * and enforcing a strict bounded stream cap throwing {@link StoragePayloadLimitExceededException}
 * (HTTP {@code 413}).
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class FileStorageUploadGuardUtil {

  private FileStorageUploadGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Rejects blocked or non-allowlisted extensions prior to reading any upload bytes. */
  public static void assertExtensionAllowedBeforeRead(
      final String originalFilename, final FileStorageProperties properties) {
    if (Objects.isNull(properties)) {
      return;
    }
    final String ext = extractLowercaseExtension(originalFilename);
    assertNotInBlockedList(ext, properties.getBlockedExtensions());
    assertInAllowedListIfConfigured(ext, properties.getAllowedExtensions());
  }

  /** Extracts lowercase file extension without leading dot, or empty string when absent. */
  public static String extractLowercaseExtension(final String originalFilename) {
    if (Objects.isNull(originalFilename)) {
      return CommonConstant.EMPTY_STRING;
    }
    final int dotIdx = originalFilename.lastIndexOf(CommonConstant.DOT_SEPARATOR);
    if (dotIdx < CommonConstant.ZERO) {
      return CommonConstant.EMPTY_STRING;
    }
    if (dotIdx >= originalFilename.length() - CommonConstant.ONE) {
      return CommonConstant.EMPTY_STRING;
    }
    return originalFilename.substring(dotIdx + CommonConstant.ONE).trim().toLowerCase(Locale.ROOT);
  }

  /** Rejects active markup/script extensions before buffering multipart streams. */
  public static void assertNotInBlockedList(
      final String ext, final List<String> blockedExtensions) {
    if (ext.isEmpty()) {
      return;
    }
    if (Objects.isNull(blockedExtensions)) {
      return;
    }
    for (final String blocked : blockedExtensions) {
      if (ext.equalsIgnoreCase(blocked)) {
        throw new StorageConfigurationException(
            CommonConstant.STR_ALLOWED_EXTENSIONS,
            StorageConstant.ERR_BLOCKED_EXTENSION
                + ext
                + StorageConstant.ERR_BLOCKED_EXTENSION_OVERRIDE_HINT);
      }
    }
  }

  /** Rejects extensions absent from a non-empty {@code allowedExtensions} allowlist. */
  public static void assertInAllowedListIfConfigured(
      final String ext, final List<String> allowedExtensions) {
    if (Objects.isNull(allowedExtensions)) {
      return;
    }
    if (allowedExtensions.isEmpty()) {
      return;
    }
    for (final String allowed : allowedExtensions) {
      if (ext.equalsIgnoreCase(allowed)) {
        return;
      }
    }
    throw new StorageConfigurationException(
        CommonConstant.STR_ALLOWED_EXTENSIONS,
        CommonConstant.STR_FILE_EXTENSION + ext + CommonConstant.STR_IS_NOT_PERMITTED);
  }

  /** Reads multipart stream up to {@code maxBytes}, throwing HTTP {@code 413} on overflow. */
  public static byte[] readBoundedUploadBytes(
      final Object file, final long maxBytes, final String filename) throws Exception {
    if (file instanceof byte[] rawBytes) {
      assertWithinByteLimit(rawBytes.length, maxBytes);
      return rawBytes;
    }
    final Method getInputStream =
        ReflectionMetadataCacheUtil.resolveMethod(
            file.getClass(), StorageConstant.METHOD_GET_INPUT_STREAM);
    if (Objects.isNull(getInputStream)) {
      final byte[] fallback = MultipartFileReflectionUtil.readBytes(file);
      assertWithinByteLimit(fallback.length, maxBytes);
      return fallback;
    }
    try (final InputStream in = (InputStream) getInputStream.invoke(file)) {
      return drainBoundedStream(in, maxBytes, filename);
    }
  }

  /** Drains {@code in} with a strict {@code maxBytes} cap, aborting immediately with HTTP 413. */
  public static byte[] drainBoundedStream(
      final InputStream in, final long maxBytes, final String filename) throws Exception {
    if (Objects.isNull(in)) {
      throw new StorageException(
          CommonConstant.STR_UPLOAD_FILE,
          filename,
          CommonConstant.STR_UPLOADED_FILE_PAYLOAD_CANNOT_BE_NULL);
    }
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    final byte[] buffer = new byte[StorageConstant.STREAM_BUFFER_SIZE];
    long total = CommonConstant.ZERO_LONG;
    int read = in.read(buffer);
    while (read != -1) {
      total = total + read;
      assertWithinByteLimit(total, maxBytes);
      out.write(buffer, CommonConstant.ZERO, read);
      read = in.read(buffer);
    }
    return out.toByteArray();
  }

  /** Throws {@link StoragePayloadLimitExceededException} (HTTP 413) when exceeding limit. */
  public static void assertWithinByteLimit(final long actualBytes, final long maxBytes) {
    if (maxBytes <= CommonConstant.ZERO_LONG) {
      return;
    }
    if (actualBytes > maxBytes) {
      throw new StoragePayloadLimitExceededException(actualBytes, maxBytes);
    }
  }
}
