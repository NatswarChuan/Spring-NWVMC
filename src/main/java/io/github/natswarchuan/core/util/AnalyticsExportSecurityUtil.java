package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java stateless utility enforcing field-level security checks before analytics queries and
 * safely detaching entities prior to export masking so Hibernate never flushes masked values back.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class AnalyticsExportSecurityUtil {

  private AnalyticsExportSecurityUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves groupBy or value field parameters from query parameter maps safely.
   *
   * @param queryParams incoming request query parameter map
   * @param primaryKey primary parameter name
   * @param fallbackKey legacy alias parameter name
   * @return trimmed field path or {@code null}
   */
  public static String resolveParamAlias(
      final Map<String, String> queryParams, final String primaryKey, final String fallbackKey) {
    final String primary = queryParams.get(primaryKey);
    if (hasNonBlankValue(primary)) {
      return primary.trim();
    }
    final String secondary = queryParams.get(fallbackKey);
    if (Objects.isNull(secondary)) {
      return null;
    }
    return secondary.trim();
  }

  /** Returns {@code true} when {@code value} is non-null and not blank. */
  public static boolean hasNonBlankValue(final String value) {
    if (Objects.isNull(value)) {
      return false;
    }
    return !value.isBlank();
  }

  /**
   * Rejects analytics or distinct queries targeting a {@code @FieldSecurity}-protected field when
   * the caller lacks required view authorities.
   *
   * @param entityClass target domain entity class
   * @param fieldPath requested field or dot-path
   * @param maskingHelper optional field masking helper
   */
  public static void assertCallerCanViewField(
      final Class<?> entityClass,
      final String fieldPath,
      final FieldSecurityMaskingHelper maskingHelper) {
    if (Objects.isNull(maskingHelper)) {
      return;
    }
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (Objects.isNull(fieldPath)) {
      return;
    }
    if (!maskingHelper.canCallerViewField(entityClass, fieldPath)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldPath);
    }
  }

  /**
   * Detaches all retrieved export entities from the JPA persistence context before invoking
   * in-place field masking so dirty-checking never writes mask placeholders into database storage.
   *
   * @param <E> entity type
   * @param entityManager container JPA EntityManager (nullable)
   * @param maskingHelper field security masking helper (nullable)
   * @param records exported records
   * @return detached and masked record list
   */
  public static <E> List<E> detachAndMask(
      final EntityManager entityManager,
      final FieldSecurityMaskingHelper maskingHelper,
      final List<E> records) {
    if (Objects.isNull(records)) {
      return records;
    }
    if (Objects.isNull(maskingHelper)) {
      return records;
    }
    detachAllIfManaged(entityManager, records);
    return maskingHelper.applyMasking(records);
  }

  /**
   * Detaches each record from {@link EntityManager} safely when persistence context is present.
   *
   * @param <E> entity element type
   * @param entityManager active EntityManager (nullable)
   * @param records entity list
   */
  public static <E> void detachAllIfManaged(
      final EntityManager entityManager, final List<E> records) {
    if (Objects.isNull(entityManager)) {
      return;
    }
    for (final E record : records) {
      if (Objects.nonNull(record)) {
        entityManager.detach(record);
      }
    }
  }

  /** Rejects non-numeric {@code valueField} targets for SUM/AVG/MIN/MAX analytics with 400. */
  public static void assertNumericAnalyticsField(
      final jakarta.persistence.criteria.Path<?> valuePath, final String valueField) {
    final Class<?> type = valuePath.getJavaType();
    if (Number.class.isAssignableFrom(type)) {
      return;
    }
    if (!type.isPrimitive()) {
      throw new io.github.natswarchuan.exception.InvalidParameterException(
          valueField, type.getSimpleName());
    }
    if (Objects.equals(type, boolean.class)) {
      throw new io.github.natswarchuan.exception.InvalidParameterException(
          valueField, type.getSimpleName());
    }
    if (Objects.equals(type, char.class)) {
      throw new io.github.natswarchuan.exception.InvalidParameterException(
          valueField, type.getSimpleName());
    }
  }

  /** Resolves safe bounded keyset page size for streaming CSV/JSONL exports. */
  public static int resolveExportSliceSize() {
    return Math.max(
        CommonConstant.ONE,
        Math.min(CommonConstant.DEFAULT_CHUNK_SIZE, CommonConstant.MAX_PAGE_SIZE));
  }
}
