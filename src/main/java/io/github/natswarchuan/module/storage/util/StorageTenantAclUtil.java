package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.LocalTenantAclCheckDto;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Pure stateless tenant-scoping utility enforcing namespace prefixes on storage keys and blocking
 * cross-tenant object read/delete/metadata/presign access across Local Disk and AWS S3 providers.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class StorageTenantAclUtil {

  private StorageTenantAclUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Returns trimmed active tenant identifier when tenant-namespaced keys are enabled, else null. */
  public static String resolveActiveNamespace(final FileStorageProperties properties) {
    if (Objects.isNull(properties)) {
      return null;
    }
    if (!properties.isTenantNamespacedKeys()) {
      return null;
    }
    if (!TenantContextHolder.isTenantBound()) {
      return null;
    }
    final String tenantId = TenantContextHolder.getTenantId();
    if (Objects.isNull(tenantId)) {
      return null;
    }
    final String trimmed = tenantId.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return io.github.natswarchuan.module.security.util.TenantIdentifierValidatorUtil
        .assertValidTenantId(trimmed);
  }

  /** Prefixes a relative storage folder with the active tenant namespace when present. */
  public static String applyTenantFolderPrefix(
      final FileStorageProperties properties, final String rawFolder) {
    final String tenant = resolveActiveNamespace(properties);
    if (Objects.isNull(tenant)) {
      return rawFolder;
    }
    if (Objects.isNull(rawFolder)) {
      return tenant;
    }
    final String trimmed = rawFolder.trim();
    if (trimmed.isEmpty()) {
      return tenant;
    }
    if (trimmed.equals(tenant)) {
      return trimmed;
    }
    if (trimmed.startsWith(tenant + CommonConstant.SLASH_SEPARATOR)) {
      return trimmed;
    }
    return tenant + CommonConstant.SLASH_SEPARATOR + trimmed;
  }

  /** Verifies that a resolved local file path stays strictly beneath the active tenant directory. */
  public static void assertLocalPathInTenantNamespace(final LocalTenantAclCheckDto check) {
    final String tenant = resolveActiveNamespace(check.getProperties());
    if (Objects.isNull(tenant)) {
      return;
    }
    assertNoTraversalSegments(check.getFileIdentifier());
    final Path baseDir = check.getBaseDirectory().toAbsolutePath().normalize();
    final Path tenantRoot = baseDir.resolve(tenant).normalize();
    if (!tenantRoot.startsWith(baseDir)) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), check.getFileIdentifier());
    }
    final Path normalizedTarget = check.getResolvedFilePath().toAbsolutePath().normalize();
    if (!normalizedTarget.startsWith(tenantRoot)) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), check.getFileIdentifier());
    }
  }

  /** Verifies that an object key is free of traversal segments and scoped to active tenant. */
  public static void assertObjectKeyInTenantNamespace(
      final FileStorageProperties properties, final String objectKey) {
    if (Objects.isNull(objectKey)) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), CommonConstant.STR_NULL);
    }
    if (objectKey.isBlank()) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), CommonConstant.EMPTY_STRING);
    }
    assertNoTraversalSegments(objectKey);
    final String tenant = resolveActiveNamespace(properties);
    if (Objects.isNull(tenant)) {
      return;
    }
    if (!objectKey.startsWith(tenant + CommonConstant.SLASH_SEPARATOR)) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), objectKey);
    }
  }

  /** Rejects relative parent traversal, backslashes, NUL bytes, and absolute-root S3 keys. */
  public static void assertNoTraversalSegments(final String objectKey) {
    if (objectKey.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), objectKey);
    }
    if (objectKey.contains(StorageConstant.KEY_TRAVERSAL_DOUBLE_DOT)) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), objectKey);
    }
    if (objectKey.contains(StorageConstant.KEY_TRAVERSAL_BACKSLASH)) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), objectKey);
    }
    if (objectKey.indexOf(CommonConstant.ZERO) >= CommonConstant.ZERO) {
      throw new AccessDeniedBusinessException(
          StorageTenantAclUtil.class.getSimpleName(), objectKey);
    }
  }
}
