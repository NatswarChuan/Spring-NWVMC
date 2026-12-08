package io.github.natswarchuan.module.security.helper;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import io.github.natswarchuan.module.security.dto.DatabasePermissionDefinitionDto;
import io.github.natswarchuan.module.security.dto.DatabasePolicyRuleDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacEntityDescriptorDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacSnapshotDto;
import io.github.natswarchuan.module.security.dto.DatabaseUserRoleAssignmentDto;
import io.github.natswarchuan.module.security.exception.DatabaseRbacUnavailableException;
import io.github.natswarchuan.module.security.util.DatabaseRbacMetadataUtil;
import jakarta.persistence.EntityManager;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper managing L1 Caffeine snapshot caching and metadata discovery for database-driven RBAC.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
@AutoComponent
public final class DatabaseRbacSnapshotLoaderHelper {

  private final EntityManager entityManager;
  private final ControllerToApiProperties frameworkProperties;
  private final DatabaseRbacRowMapperHelper rowMapperHelper;
  private final Cache<String, DatabaseRbacSnapshotDto> snapshotCache;
  private final AtomicReference<DatabaseRbacEntityDescriptorDto> cachedDescriptor;
  private final AtomicReference<DatabaseRbacSnapshotDto> lastKnownGoodSnapshot;

  /**
   * Constructs loader helper with container EntityManager, properties, and row mapper.
   *
   * @param entityManager container JPA EntityManager
   * @param frameworkProperties bound framework properties
   * @param rowMapperHelper row mapper converting JPA entities to immutable DTOs
   */
  public DatabaseRbacSnapshotLoaderHelper(
      final EntityManager entityManager,
      final ControllerToApiProperties frameworkProperties,
      final DatabaseRbacRowMapperHelper rowMapperHelper) {
    this.entityManager = entityManager;
    this.frameworkProperties = frameworkProperties;
    this.rowMapperHelper = resolveRowMapper(rowMapperHelper);
    this.snapshotCache =
        Caffeine.newBuilder().maximumSize(DatabaseRbacConstant.SNAPSHOT_CACHE_MAX_SIZE).build();
    this.cachedDescriptor = new AtomicReference<>();
    this.lastKnownGoodSnapshot = new AtomicReference<>();
  }

  /**
   * Backward-compatible constructor initializing a default {@link DatabaseRbacRowMapperHelper}.
   *
   * @param entityManager container JPA EntityManager
   * @param frameworkProperties bound framework properties
   */
  public DatabaseRbacSnapshotLoaderHelper(
      final EntityManager entityManager, final ControllerToApiProperties frameworkProperties) {
    this(entityManager, frameworkProperties, new DatabaseRbacRowMapperHelper());
  }

  /**
   * Returns a non-null row mapper instance when tests supply null.
   *
   * @param candidate injected row mapper candidate
   * @return resolved {@link DatabaseRbacRowMapperHelper}
   */
  public DatabaseRbacRowMapperHelper resolveRowMapper(
      final DatabaseRbacRowMapperHelper candidate) {
    if (Objects.nonNull(candidate)) {
      return candidate;
    }
    return new DatabaseRbacRowMapperHelper();
  }

  /** Invalidates all cached database RBAC snapshots immediately. */
  public void invalidateAll() {
    log.info(LogConstant.START_METHOD, DatabaseRbacConstant.OP_INVALIDATE_DB_RBAC);
    this.snapshotCache.invalidateAll();
    log.info(LogConstant.FINISH_METHOD, DatabaseRbacConstant.OP_INVALIDATE_DB_RBAC);
  }

  /**
   * Returns whether database RBAC scanning is currently enabled.
   *
   * @return {@code true} when active
   */
  public boolean isDatabaseRbacEnabled() {
    if (Objects.isNull(this.frameworkProperties)) {
      return false;
    }
    final SecurityPolicyProperties security = this.frameworkProperties.getSecurity();
    if (Objects.isNull(security)) {
      return false;
    }
    if (!security.isEnabled()) {
      return false;
    }
    return security.isDynamicDatabaseRbacEnabled();
  }

  /**
   * Returns whether entities lacking explicit annotations should be denied by default.
   *
   * @return {@code true} when default-deny security posture is active
   */
  public boolean isDefaultDenyUnannotatedEntities() {
    if (Objects.isNull(this.frameworkProperties)) {
      return false;
    }
    final SecurityPolicyProperties security = this.frameworkProperties.getSecurity();
    if (Objects.isNull(security)) {
      return false;
    }
    if (!security.isEnabled()) {
      return false;
    }
    return security.isDefaultDenyUnannotatedEntities();
  }

  /**
   * Returns cached entity descriptor discovered from the JPA metamodel.
   *
   * @return discovered {@link DatabaseRbacEntityDescriptorDto}
   */
  public DatabaseRbacEntityDescriptorDto resolveDescriptor() {
    final DatabaseRbacEntityDescriptorDto current = this.cachedDescriptor.get();
    if (Objects.nonNull(current)) {
      return current;
    }
    final DatabaseRbacEntityDescriptorDto discovered =
        DatabaseRbacMetadataUtil.discoverDescriptor(this.entityManager);
    this.cachedDescriptor.compareAndSet(null, discovered);
    return this.cachedDescriptor.get();
  }

  /**
   * Returns a cached snapshot or loads a fresh copy when missing or expired.
   *
   * @return current {@link DatabaseRbacSnapshotDto}
   */
  public DatabaseRbacSnapshotDto getOrLoadSnapshot() {
    if (!isDatabaseRbacEnabled()) {
      return DatabaseRbacSnapshotDto.builder().build();
    }
    final DatabaseRbacEntityDescriptorDto descriptor = resolveDescriptor();
    if (descriptor.getTrackedClasses().isEmpty()) {
      return DatabaseRbacSnapshotDto.builder().build();
    }
    final DatabaseRbacSnapshotDto cached =
        this.snapshotCache.getIfPresent(DatabaseRbacConstant.CACHE_KEY_SNAPSHOT);
    if (isValidCachedSnapshot(cached)) {
      return cached;
    }
    return loadFreshSnapshot(descriptor);
  }

  /**
   * Checks whether a cached snapshot instance is non-null and within its TTL window.
   *
   * @param cached cached snapshot candidate
   * @return {@code true} when usable
   */
  public boolean isValidCachedSnapshot(final DatabaseRbacSnapshotDto cached) {
    if (Objects.isNull(cached)) {
      return false;
    }
    final long ageMillis = System.currentTimeMillis() - cached.getLoadedAtEpochMillis();
    final long ttlMillis = cached.getTtlSeconds() * DatabaseRbacConstant.MILLIS_PER_SECOND;
    return ageMillis <= ttlMillis;
  }

  /**
   * Loads fresh RBAC metadata tables from JPA storage into the Caffeine snapshot cache.
   *
   * @param descriptor entity descriptor
   * @return compiled {@link DatabaseRbacSnapshotDto}
   */
  public DatabaseRbacSnapshotDto loadFreshSnapshot(
      final DatabaseRbacEntityDescriptorDto descriptor) {
    if (Objects.isNull(this.entityManager)) {
      return DatabaseRbacSnapshotDto.builder().build();
    }
    log.debug(LogConstant.START_METHOD, DatabaseRbacConstant.OP_RELOAD_DB_RBAC);
    try {
      final Map<String, Set<String>> rolePerms =
          this.rowMapperHelper.queryRolePermissions(this.entityManager, descriptor);
      final List<DatabasePermissionDefinitionDto> perms =
          this.rowMapperHelper.queryPermissions(this.entityManager, descriptor);
      final Map<String, List<DatabaseUserRoleAssignmentDto>> assignments =
          this.rowMapperHelper.queryUserRoleAssignments(this.entityManager, descriptor);
      final List<DatabasePolicyRuleDto> policies =
          this.rowMapperHelper.queryPolicyRules(this.entityManager, descriptor);
      final DatabaseRbacSnapshotDto snapshot =
          DatabaseRbacSnapshotDto.builder()
              .loadedAtEpochMillis(System.currentTimeMillis())
              .ttlSeconds(resolveTtlSeconds())
              .roleToPermissions(Collections.unmodifiableMap(rolePerms))
              .permissions(Collections.unmodifiableList(perms))
              .subjectAssignments(Collections.unmodifiableMap(assignments))
              .policies(Collections.unmodifiableList(policies))
              .trackedClasses(descriptor.getTrackedClasses())
              .build();
      this.snapshotCache.put(DatabaseRbacConstant.CACHE_KEY_SNAPSHOT, snapshot);
      this.lastKnownGoodSnapshot.set(snapshot);
      log.debug(
          DatabaseRbacConstant.LOG_SNAPSHOT_LOADED,
          rolePerms.size(),
          perms.size(),
          assignments.size(),
          policies.size());
      return snapshot;
    } catch (final Exception ex) {
      log.error(DatabaseRbacConstant.LOG_LOAD_FAILED, ex.getMessage(), ex);
      final DatabaseRbacSnapshotDto fallback = this.lastKnownGoodSnapshot.get();
      if (isWithinStaleGraceWindow(fallback)) {
        return fallback;
      }
      throw new DatabaseRbacUnavailableException();
    }
  }

  /**
   * Checks whether a cached fallback snapshot lies within {@code ttlSeconds + staleGraceSeconds}.
   *
   * @param fallback last-known-good snapshot candidate
   * @return {@code true} when usable within grace ceiling
   */
  public boolean isWithinStaleGraceWindow(final DatabaseRbacSnapshotDto fallback) {
    if (Objects.isNull(fallback)) {
      return false;
    }
    final long graceSeconds = resolveStaleGraceSeconds();
    final long maxAgeMillis =
        (fallback.getTtlSeconds() + graceSeconds) * DatabaseRbacConstant.MILLIS_PER_SECOND;
    final long ageMillis = System.currentTimeMillis() - fallback.getLoadedAtEpochMillis();
    if (ageMillis > maxAgeMillis) {
      log.warn(DatabaseRbacConstant.LOG_STALE_GRACE_EXPIRED, Long.valueOf(maxAgeMillis));
      return false;
    }
    return true;
  }

  /**
   * Resolves configured stale-snapshot grace window in seconds (non-negative).
   *
   * @return stale grace seconds
   */
  public long resolveStaleGraceSeconds() {
    if (Objects.isNull(this.frameworkProperties)) {
      return SecurityConstant.DEFAULT_DB_RBAC_STALE_GRACE_SECONDS;
    }
    final SecurityPolicyProperties security = this.frameworkProperties.getSecurity();
    if (Objects.isNull(security)) {
      return SecurityConstant.DEFAULT_DB_RBAC_STALE_GRACE_SECONDS;
    }
    if (security.getDatabaseRbacStaleGraceSeconds() < CommonConstant.ZERO_LONG) {
      return CommonConstant.ZERO_LONG;
    }
    return security.getDatabaseRbacStaleGraceSeconds();
  }

  /**
   * Resolves configured snapshot TTL in seconds.
   *
   * @return positive TTL seconds
   */
  public long resolveTtlSeconds() {
    if (Objects.isNull(this.frameworkProperties)) {
      return SecurityConstant.DEFAULT_DB_RBAC_CACHE_TTL_SECONDS;
    }
    final SecurityPolicyProperties security = this.frameworkProperties.getSecurity();
    if (Objects.isNull(security)) {
      return SecurityConstant.DEFAULT_DB_RBAC_CACHE_TTL_SECONDS;
    }
    if (security.getDatabaseRbacCacheTtlSeconds() <= CommonConstant.ZERO) {
      return SecurityConstant.DEFAULT_DB_RBAC_CACHE_TTL_SECONDS;
    }
    return security.getDatabaseRbacCacheTtlSeconds();
  }
}
