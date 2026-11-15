package io.github.natswarchuan.common.context;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Objects;

/**
 * Thread-bound context holder maintaining the active client TimeZone for the current request.
 *
 * <p>Strict adherence to zero-defect directives:
 * <ul>
 *   <li>100% public methods, zero private functions.</li>
 *   <li>Zero direct null checks, using {@link Objects}.</li>
 *   <li>Flat guard clauses, maximum 1 boolean condition per if.</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class TimeZoneContextHolder {

  private TimeZoneContextHolder() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Sets the active request timezone into the thread-local context.
   *
   * @param zoneId target ZoneId
   */
  public static void setTimeZone(final ZoneId zoneId) {
    if (Objects.isNull(zoneId)) {
      ReflectionCacheConstant.CURRENT_ZONE_CONTEXT.remove();
      return;
    }
    ReflectionCacheConstant.CURRENT_ZONE_CONTEXT.set(zoneId);
  }

  /**
   * Retrieves the active request timezone or falls back to UTC (ZoneOffset.UTC).
   *
   * @return active ZoneId
   */
  public static ZoneId getTimeZone() {
    final ZoneId zone = ReflectionCacheConstant.CURRENT_ZONE_CONTEXT.get();
    if (Objects.nonNull(zone)) {
      return zone;
    }
    return ZoneOffset.UTC;
  }

  /**
   * Clears the active thread-local timezone to prevent memory leaks in pooled worker threads.
   */
  public static void clear() {
    ReflectionCacheConstant.CURRENT_ZONE_CONTEXT.remove();
  }

  /**
   * Parses timezone identifier string safely, falling back to UTC if invalid.
   *
   * @param timeZoneStr string representation (e.g. "Asia/Ho_Chi_Minh", "+07:00", "UTC")
   * @return valid ZoneId
   */
  public static ZoneId parseZoneIdSafe(final String timeZoneStr) {
    if (Objects.isNull(timeZoneStr)) {
      return ZoneOffset.UTC;
    }
    final String trimmed = timeZoneStr.trim();
    if (trimmed.isEmpty()) {
      return ZoneOffset.UTC;
    }
    try {
      return ZoneId.of(trimmed);
    } catch (final Exception ex) {
      return ZoneOffset.UTC;
    }
  }
}

