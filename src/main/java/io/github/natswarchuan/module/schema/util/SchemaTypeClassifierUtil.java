package io.github.natswarchuan.module.schema.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.Objects;

/**
 * Pure stateless classifier identifying temporal, numeric, integral, and boolean Java scalar types
 * for JSON Schema, TypeScript, and Zod code generation.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class SchemaTypeClassifierUtil {

  private SchemaTypeClassifierUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Checks whether class represents a supported temporal date, time, or instant type. */
  public static boolean isTemporalType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Objects.equals(clazz, Date.class)) {
      return true;
    }
    if (Objects.equals(clazz, Instant.class)) {
      return true;
    }
    if (Objects.equals(clazz, LocalDateTime.class)) {
      return true;
    }
    if (Objects.equals(clazz, OffsetDateTime.class)) {
      return true;
    }
    if (Objects.equals(clazz, ZonedDateTime.class)) {
      return true;
    }
    if (Objects.equals(clazz, LocalTime.class)) {
      return true;
    }
    if (Objects.equals(clazz, OffsetTime.class)) {
      return true;
    }
    return Objects.equals(clazz, LocalDate.class);
  }

  /** Checks whether class represents a wrapper or primitive numeric type. */
  public static boolean isNumericType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Number.class.isAssignableFrom(clazz)) {
      return true;
    }
    if (clazz.isPrimitive()) {
      return isPrimitiveNumeric(clazz);
    }
    return false;
  }

  /** Checks whether a primitive class represents a numeric scalar. */
  public static boolean isPrimitiveNumeric(final Class<?> clazz) {
    if (Objects.equals(clazz, int.class)) {
      return true;
    }
    if (Objects.equals(clazz, long.class)) {
      return true;
    }
    if (Objects.equals(clazz, double.class)) {
      return true;
    }
    if (Objects.equals(clazz, float.class)) {
      return true;
    }
    if (Objects.equals(clazz, short.class)) {
      return true;
    }
    return Objects.equals(clazz, byte.class);
  }

  /** Checks whether class represents an integral integer or long type. */
  public static boolean isIntegerType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Objects.equals(clazz, Integer.class)) {
      return true;
    }
    if (Objects.equals(clazz, Long.class)) {
      return true;
    }
    if (Objects.equals(clazz, int.class)) {
      return true;
    }
    return Objects.equals(clazz, long.class);
  }

  /** Checks whether class represents a wrapper or primitive boolean type. */
  public static boolean isBooleanType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Objects.equals(clazz, Boolean.class)) {
      return true;
    }
    return Objects.equals(clazz, boolean.class);
  }
}
