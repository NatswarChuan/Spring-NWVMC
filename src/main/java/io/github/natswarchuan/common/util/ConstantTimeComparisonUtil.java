package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;

/**
 * Pure Java utility providing constant-time comparison primitives via {@link
 * MessageDigest#isEqual(byte[], byte[])} to prevent timing side-channel leaks on tokens, payload
 * digests, and HMAC signatures.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class ConstantTimeComparisonUtil {

  private ConstantTimeComparisonUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Compares two UTF-8 strings using constant-time byte comparison.
   *
   * @param left first string candidate
   * @param right second string candidate
   * @return {@code true} if both non-null strings contain identical UTF-8 byte sequences
   */
  public static boolean constantTimeEquals(final String left, final String right) {
    if (Objects.isNull(left)) {
      return false;
    }
    if (Objects.isNull(right)) {
      return false;
    }
    final byte[] leftBytes = left.getBytes(StandardCharsets.UTF_8);
    final byte[] rightBytes = right.getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(leftBytes, rightBytes);
  }
}
