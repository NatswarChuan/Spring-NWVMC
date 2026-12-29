package io.github.natswarchuan.module.cluster.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.config.properties.ClusterProperties;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.util.RedisClientBridgeUtil;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.timetravel.provider.AuditTrailStoreProvider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Multi-pod Redis {@link AuditTrailStoreProvider} storing tenant-scoped chronological JSON audit
 * lists atomically via Lua {@code RPUSH + LTRIM + EXPIRE}.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Slf4j
public final class RedisAuditTrailStoreProvider implements AuditTrailStoreProvider {

  private final RuntimeContext frameworkContext;
  private final AtomicReference<Object> templateRef;
  private final String keyPrefix;
  private final int maxEntries;
  private final long ttlSeconds;

  /** Primary DI constructor resolving {@code StringRedisTemplate} lazily from context. */
  public RedisAuditTrailStoreProvider(
      final RuntimeContext frameworkContext, final ControllerToApiProperties properties) {
    this.frameworkContext = frameworkContext;
    this.templateRef = new AtomicReference<>();
    this.keyPrefix =
        RedisClientBridgeUtil.resolveKeyPrefix(properties) + ClusterConstant.PREFIX_AUDIT;
    final ClusterProperties cluster = resolveCluster(properties);
    this.maxEntries = Math.max(CommonConstant.ONE, cluster.getAuditMaxEntriesPerEntity());
    this.ttlSeconds =
        Math.max(ClusterConstant.MIN_AUDIT_TTL_SECONDS, cluster.getAuditTtlSeconds());
  }

  /** Direct constructor for unit tests with default 30-day retention TTL. */
  public RedisAuditTrailStoreProvider(
      final Object stringRedisTemplate, final String keyPrefix, final int maxEntries) {
    this(stringRedisTemplate, keyPrefix, maxEntries, ClusterConstant.DEFAULT_AUDIT_TTL_SECONDS);
  }

  /** Direct constructor for unit tests providing a stubbed template and explicit TTL. */
  public RedisAuditTrailStoreProvider(
      final Object stringRedisTemplate,
      final String keyPrefix,
      final int maxEntries,
      final long ttlSeconds) {
    this.frameworkContext = null;
    this.templateRef = new AtomicReference<>(stringRedisTemplate);
    this.keyPrefix =
        Objects.requireNonNullElse(keyPrefix, ClusterConstant.DEFAULT_KEY_PREFIX)
            + ClusterConstant.PREFIX_AUDIT;
    this.maxEntries = Math.max(CommonConstant.ONE, maxEntries);
    this.ttlSeconds = Math.max(ClusterConstant.MIN_AUDIT_TTL_SECONDS, ttlSeconds);
  }

  /** Resolves non-null cluster properties defaulting safely when unset. */
  public ClusterProperties resolveCluster(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return new ClusterProperties();
    }
    return Objects.requireNonNullElseGet(properties.getCluster(), ClusterProperties::new);
  }

  /** Builds tenant-scoped Redis audit list key for an entity identifier. */
  public String buildAuditKey(final String entityName, final UUID entityId) {
    return buildAuditKey(entityName, String.valueOf(entityId));
  }

  /** Builds tenant-scoped Redis audit list key for a string entity identifier. */
  public String buildAuditKey(final String entityName, final String entityId) {
    String tenantSegment = CommonConstant.EMPTY_STRING;
    if (TenantContextHolder.isTenantBound()) {
      tenantSegment = TenantContextHolder.getTenantId() + ClusterConstant.AUDIT_KEY_SEPARATOR;
    }
    return keyPrefix
        + tenantSegment
        + entityName
        + ClusterConstant.AUDIT_KEY_SEPARATOR
        + entityId;
  }

  /** {@inheritDoc} */
  @Override
  public void recordAudit(final EntityAuditRecordDto record) {
    if (Objects.isNull(record)) {
      return;
    }
    if (Objects.isNull(record.getEntityType())) {
      return;
    }
    if (Objects.isNull(record.getEntityId())) {
      return;
    }
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final String key = buildAuditKey(record.getEntityType(), record.getEntityId());
    try {
      final ObjectMapper mapper = resolveObjectMapper();
      final String json = mapper.writeValueAsString(record);
      final long startIdx = -Math.max(CommonConstant.ONE, maxEntries);
      RedisClientBridgeUtil.executeLongScript(
          template,
          ClusterConstant.LUA_AUDIT_RPUSH_TRIM_EXPIRE,
          List.of(key),
          new Object[] {json, String.valueOf(startIdx), String.valueOf(ttlSeconds)});
      RedisClientBridgeUtil.recordClusterMetric(
          frameworkContext, ClusterConstant.SUBSYSTEM_AUDIT,
          io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_ALLOWED);
    } catch (final Exception ex) {
      RedisClientBridgeUtil.recordClusterMetric(
          frameworkContext, ClusterConstant.SUBSYSTEM_AUDIT,
          io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_DENIED);
      log.warn(ClusterConstant.LOG_WARN_AUDIT_REDIS_FAILED, key, ex.getMessage());
    }
  }

  /** {@inheritDoc} */
  @Override
  public List<EntityAuditRecordDto> findAuditRecords(
      final String entityName, final UUID entityId) {
    if (Objects.isNull(entityName)) {
      return Collections.emptyList();
    }
    if (Objects.isNull(entityId)) {
      return Collections.emptyList();
    }
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final String key = buildAuditKey(entityName, entityId);
    final List<String> rawItems = RedisClientBridgeUtil.readList(template, key);
    if (rawItems.isEmpty()) {
      return Collections.emptyList();
    }
    final ObjectMapper mapper = resolveObjectMapper();
    final List<EntityAuditRecordDto> parsed = new ArrayList<>(rawItems.size());
    for (final String item : rawItems) {
      parseSingleAuditRecord(mapper, item, parsed);
    }
    return parsed;
  }

  /** Resolves host {@link ObjectMapper} bean from {@link RuntimeContext} or shared fallback. */
  public ObjectMapper resolveObjectMapper() {
    if (Objects.nonNull(frameworkContext)) {
      try {
        final ObjectMapper bean = frameworkContext.getBean(ObjectMapper.class);
        if (Objects.nonNull(bean)) {
          return bean;
        }
      } catch (final Exception ignored) {
        // Fallback to shared default mapper below
      }
    }
    return ObjectMapperFactoryUtil.resolveOrDefault(null);
  }

  /** Parses one JSON audit entry into {@code target}, logging malformed entries at DEBUG. */
  public void parseSingleAuditRecord(
      final ObjectMapper mapper, final String json, final List<EntityAuditRecordDto> target) {
    try {
      target.add(mapper.readValue(json, EntityAuditRecordDto.class));
    } catch (final Exception ex) {
      log.debug(ClusterConstant.LOG_DEBUG_AUDIT_PARSE_FAILED, ex.getMessage());
    }
  }
}
