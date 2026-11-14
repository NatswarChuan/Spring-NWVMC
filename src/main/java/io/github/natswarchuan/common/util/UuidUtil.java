package io.github.natswarchuan.common.util;

import com.github.f4b6a3.uuid.UuidCreator;
import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.Objects;
import java.util.UUID;

/**
 * Utility for generating and validating globally unique identifiers adhering to UUIDv7 (RFC 9562).
 *
 * <p>Guarantees strict chronological ordering (time-ordered epoch), optimizes database B-Tree index
 * locality, and powers O(1) Keyset Cursor Pagination across large datasets.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class UuidUtil {

  private UuidUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Generates a new {@link UUID} instance adhering to version 7 (RFC 9562).
   *
   * @return time-ordered UUIDv7 instance
   */
  public static UUID generateUuidV7() {
    return UuidCreator.getTimeOrderedEpoch();
  }

  /**
   * Generates a new UUIDv7 identifier string.
   *
   * @return canonical string representation of a newly minted UUIDv7
   */
  public static String generateUuidV7String() {
    return UuidCreator.getTimeOrderedEpoch().toString();
  }

  /**
   * Verifies whether an input string conforms to standard UUID formatting.
   *
   * @param uuidStr string to validate
   * @return {@code true} if the string is a valid UUID, {@code false} otherwise
   */
  public static boolean isValidUuid(final String uuidStr) {
    if (Objects.isNull(uuidStr)) {
      return false;
    }
    final String trimmed = uuidStr.trim();
    if (trimmed.isEmpty()) {
      return false;
    }
    try {
      UUID.fromString(trimmed);
      return true;
    } catch (final IllegalArgumentException ex) {
      return false;
    }
  }
}
