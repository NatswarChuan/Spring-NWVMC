package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure magic-byte signature validator detecting spoofed file extensions across common binary
 * formats (PNG, JPEG, GIF, PDF, ZIP) before persisting uploaded content.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class StorageMagicByteUtil {

  private StorageMagicByteUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Verifies that leading file header bytes match known signatures for {@code extension} when raw
   * bytes are present.
   *
   * @param extension lowercase file extension without leading dot
   * @param contentBytes uploaded file bytes (nullable for streaming metadata checks)
   */
  public static void assertMagicBytesMatchExtension(
      final String extension, final byte[] contentBytes) {
    if (Objects.isNull(extension)) {
      return;
    }
    if (Objects.isNull(contentBytes)) {
      return;
    }
    if (contentBytes.length == CommonConstant.ZERO) {
      return;
    }
    final String ext = extension.toLowerCase(Locale.ROOT);
    if (!isSignatureValidForExtension(ext, contentBytes)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_ALLOWED_EXTENSIONS,
          StorageConstant.ERR_MIME_MAGIC_MISMATCH + ext);
    }
  }

  /** Validates magic header bytes for known binary extensions; unknown extensions pass. */
  public static boolean isSignatureValidForExtension(final String ext, final byte[] bytes) {
    if (Objects.equals(ext, StorageConstant.EXT_PNG)) {
      return startsWithBytes(bytes, new int[] {0x89, 0x50, 0x4E, 0x47});
    }
    if (Objects.equals(ext, StorageConstant.EXT_JPG)) {
      return startsWithBytes(bytes, new int[] {0xFF, 0xD8, 0xFF});
    }
    if (Objects.equals(ext, StorageConstant.EXT_JPEG)) {
      return startsWithBytes(bytes, new int[] {0xFF, 0xD8, 0xFF});
    }
    if (Objects.equals(ext, StorageConstant.EXT_GIF)) {
      return startsWithBytes(bytes, new int[] {0x47, 0x49, 0x46, 0x38});
    }
    if (Objects.equals(ext, StorageConstant.EXT_PDF)) {
      return startsWithBytes(bytes, new int[] {0x25, 0x50, 0x44, 0x46});
    }
    if (Objects.equals(ext, StorageConstant.EXT_ZIP)) {
      return startsWithBytes(bytes, new int[] {0x50, 0x4B, 0x03, 0x04});
    }
    return true;
  }

  /** Compares leading unsigned bytes of {@code payload} against {@code expectedPrefix}. */
  public static boolean startsWithBytes(final byte[] payload, final int[] expectedPrefix) {
    if (payload.length < expectedPrefix.length) {
      return false;
    }
    for (int i = CommonConstant.ZERO; i < expectedPrefix.length; i++) {
      if ((payload[i] & 0xFF) != expectedPrefix[i]) {
        return false;
      }
    }
    return true;
  }
}
