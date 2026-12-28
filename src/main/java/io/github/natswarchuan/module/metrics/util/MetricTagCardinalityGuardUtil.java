package io.github.natswarchuan.module.metrics.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import java.util.Objects;
import java.util.Set;

/**
 * Pure stateless Micrometer tag sanitization and cardinality guardrail utility preventing OOM
 * time-series explosions caused by dynamic UUIDs, numeric IDs, or unbounded raw tag strings.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class MetricTagCardinalityGuardUtil {

  private MetricTagCardinalityGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Normalizes dynamic IDs and bounds distinct values tracked in caller-owned {@code seen}. */
  public static String guardTagValue(final String rawValue, final Set<String> seen) {
    final String sanitized = sanitizeTagValue(rawValue);
    if (Objects.isNull(seen)) {
      return sanitized;
    }
    if (seen.contains(sanitized)) {
      return sanitized;
    }
    if (seen.size() >= MetricConstant.MAX_TAG_CARDINALITY) {
      return MetricConstant.TAG_OVERFLOW_OTHER;
    }
    seen.add(sanitized);
    return sanitized;
  }

  /** Normalizes null/blank text, collapses UUID/integer segments, and truncates long values. */
  public static String sanitizeTagValue(final String rawValue) {
    if (Objects.isNull(rawValue)) {
      return MetricConstant.PARTITION_DEFAULT;
    }
    final String trimmed = rawValue.trim();
    if (trimmed.isEmpty()) {
      return MetricConstant.PARTITION_DEFAULT;
    }
    final String collapsed =
        MetricConstant.PATTERN_DYNAMIC_TAG_SEGMENT
            .matcher(trimmed)
            .replaceAll(MetricConstant.PLACEHOLDER_DYNAMIC_ID);
    if (collapsed.length() <= MetricConstant.MAX_TAG_LENGTH) {
      return collapsed;
    }
    return collapsed.substring(CommonConstant.ZERO, MetricConstant.MAX_TAG_LENGTH);
  }
}
