package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java stateless utility parsing comma-delimited CORS and WebSocket allowed-origin pattern
 * lists cleanly across bridge and realtime modules.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class OriginPatternUtil {

  private OriginPatternUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Splits comma-delimited origin patterns while trimming whitespace and skipping blank entries.
   *
   * @param csv comma-separated allowed origin patterns
   * @return trimmed non-empty origin pattern array
   */
  public static String[] splitOriginsCsv(final String csv) {
    if (Objects.isNull(csv)) {
      return new String[CommonConstant.ZERO];
    }
    if (csv.isBlank()) {
      return new String[CommonConstant.ZERO];
    }
    final List<String> parsed = new ArrayList<>();
    for (final String token : csv.split(CommonConstant.COMMA_SEPARATOR)) {
      final String trimmed = token.trim();
      if (!trimmed.isEmpty()) {
        parsed.add(trimmed);
      }
    }
    return parsed.toArray(new String[CommonConstant.ZERO]);
  }
}
