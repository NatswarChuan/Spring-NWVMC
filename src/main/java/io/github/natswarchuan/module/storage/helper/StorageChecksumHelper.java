package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

/**
 * Enterprise helper calculating cryptographic checksums (SHA-256) and hex digests for storage files.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@AutoComponent
public final class StorageChecksumHelper {

  /**
   * Computes the SHA-256 hex digest for an arbitrary byte array.
   *
   * @param data binary payload
   * @return lowercase hex SHA-256 string
   */
  public String calculateSha256(final byte[] data) {
    if (Objects.isNull(data)) {
      return CommonConstant.EMPTY_STRING;
    }
    try {
      final MessageDigest digest = MessageDigest.getInstance(StorageConstant.ALGORITHM_SHA256);
      final byte[] hash = digest.digest(data);
      return encodeHex(hash);
    } catch (final NoSuchAlgorithmException ex) {
      throw new StorageException(CommonConstant.STR_CALCULATE_SHA256, CommonConstant.FIELD_PAYLOAD, ex.getMessage());
    }
  }

  /**
   * Encodes a raw byte array into a lowercase hexadecimal string.
   *
   * @param bytes raw bytes
   * @return formatted hex string
   */
  public String encodeHex(final byte[] bytes) {
    if (Objects.isNull(bytes)) {
      return CommonConstant.EMPTY_STRING;
    }
    final StringBuilder hexBuilder = new StringBuilder(bytes.length * 2);
    for (final byte b : bytes) {
      hexBuilder.append(String.format(StorageConstant.FORMAT_HEX, b));
    }
    return hexBuilder.toString();
  }
}

