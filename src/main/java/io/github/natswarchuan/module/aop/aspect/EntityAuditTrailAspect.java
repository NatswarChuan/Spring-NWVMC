package io.github.natswarchuan.module.aop.aspect;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.AspectOrderConstant;
import io.github.natswarchuan.common.constant.BatchCopyConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.AuditRecordBuildRequestDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AuditTrail;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.module.aop.dto.AuditDispatchContextDto;
import io.github.natswarchuan.module.aop.util.AuditSnapshotMaskingUtil;
import io.github.natswarchuan.module.event.EntityAuditTrailEvent;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.timetravel.provider.AuditTrailStoreProvider;
import io.github.natswarchuan.module.timetravel.util.AuditFieldDiffUtil;
import jakarta.annotation.Priority;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Persistence;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

/**
 * Aspect capturing entity mutations (CREATE, UPDATE, DELETE) on {@link AuditTrail} entities,
 * recording real field diffs/tombstones in {@link AuditTrailStoreProvider} and publishing {@link
 * EntityAuditTrailEvent} domain events.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-11-06
 */
@Slf4j
@Aspect
@AutoComponent
@Priority(AspectOrderConstant.ORDER_AUDIT_TRAIL)
public class EntityAuditTrailAspect {

  private final RuntimeContext frameworkContext;
  private final ControllerToApiProperties frameworkProperties;
  private final AuditTrailStoreProvider auditTrailStoreProvider;
  private final EntityManager entityManager;

  /** Backward-compatible constructor for unit tests without store/EntityManager injection. */
  public EntityAuditTrailAspect(
      final RuntimeContext frameworkContext,
      final ControllerToApiProperties frameworkProperties) {
    this(frameworkContext, frameworkProperties, null, null);
  }

  /** Primary DI constructor recording pre/post field diffs into {@link AuditTrailStoreProvider}. */
  public EntityAuditTrailAspect(
      final RuntimeContext frameworkContext,
      final ControllerToApiProperties frameworkProperties,
      final AuditTrailStoreProvider auditTrailStoreProvider,
      final EntityManager entityManager) {
    this.frameworkContext = frameworkContext;
    this.frameworkProperties = frameworkProperties;
    this.auditTrailStoreProvider = auditTrailStoreProvider;
    this.entityManager = entityManager;
  }

  @Around(AopConstant.POINTCUT_AUDIT_TRAIL)
  public Object interceptEntityMutation(final ProceedingJoinPoint joinPoint) throws Throwable {
    if (!isAuditTrailActive()) {
      return joinPoint.proceed();
    }
    final Object[] args = joinPoint.getArgs();
    final Class<?> entityClass = extractEntityClass(args);
    if (Objects.isNull(entityClass)) {
      return joinPoint.proceed();
    }
    if (Objects.isNull(entityClass.getAnnotation(AuditTrail.class))) {
      return joinPoint.proceed();
    }
    final String methodName = joinPoint.getSignature().getName();
    final Map<String, String> beforeState = capturePreMutationState(entityClass, methodName, args);
    final Object result = joinPoint.proceed();
    dispatchAuditEvent(
        AuditDispatchContextDto.builder()
            .entityClass(entityClass)
            .methodName(methodName)
            .result(result)
            .args(args)
            .beforeState(beforeState)
            .build());
    return result;
  }

  /** Captures existing entity state prior to UPDATE/DELETE when {@link EntityManager} is wired. */
  public Map<String, String> capturePreMutationState(
      final Class<?> entityClass, final String methodName, final Object[] args) {
    final Map<String, String> before = new HashMap<>();
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
      return before;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CLONE_ENTITY)) {
      return before;
    }
    if (Objects.isNull(entityManager)) {
      return before;
    }
    final UUID targetId = resolveEntityId(null, args);
    if (Objects.isNull(targetId)) {
      return before;
    }
    final Object existing = entityManager.find(entityClass, targetId);
    if (Objects.nonNull(existing)) {
      captureFieldSnapshots(JpaProxyUnwrapUtil.unwrapIfProxy(existing), before);
    }
    return before;
  }

  /** Publishes domain event and stores real field diffs/tombstones for time-travel replay. */
  public void dispatchAuditEvent(final AuditDispatchContextDto context) {
    final Object result = context.getResult();
    if (result instanceof Collection<?> batchItems) {
      dispatchAuditBatch(context, batchItems);
      return;
    }
    dispatchSingleAuditRecord(context);
  }

  /** Emits an individual audit record for each element returned by a batch mutation method. */
  public void dispatchAuditBatch(final AuditDispatchContextDto context, final Collection<?> items) {
    for (final Object item : items) {
      if (Objects.nonNull(item)) {
        dispatchSingleAuditRecord(
            AuditDispatchContextDto.builder().entityClass(context.getEntityClass())
                .methodName(context.getMethodName()).result(item).beforeState(new HashMap<>())
                .build());
      }
    }
  }

  /** Emits one domain event and time-travel audit entry for a single mutated entity result. */
  public void dispatchSingleAuditRecord(final AuditDispatchContextDto context) {
    final Class<?> entityClass = context.getEntityClass();
    final String methodName = context.getMethodName();
    final Object result = context.getResult();
    final Map<String, String> beforeState = Objects.requireNonNullElse(context.getBeforeState(), new HashMap<>());
    log.info(LogConstant.START_METHOD_WITH_PARAM, AopConstant.OP_AUDIT_TRAIL, methodName);
    final String actor = resolveCurrentUsername();
    final String action = mapMethodToAction(methodName);
    final UUID entityId = resolveEntityId(result, context.getArgs());
    final Map<String, String> afterState = new HashMap<>();
    if (Objects.nonNull(result)) {
      captureFieldSnapshots(JpaProxyUnwrapUtil.unwrapIfProxy(result), afterState);
    }
    final EntityAuditTrailEvent event = EntityAuditTrailEvent.builder()
        .entityName(entityClass.getSimpleName()).entityId(entityId).action(action)
        .changedBy(actor).changedFields(afterState).timestamp(LocalDateTime.now()).build();
    final Map<String, String> scopeMeta = new HashMap<>();
    scopeMeta.put(BatchCopyConstant.FIELD_TENANT_ID, resolveAuditScopeValue(afterState, beforeState, BatchCopyConstant.METHOD_GET_TENANT_ID));
    scopeMeta.put(BatchCopyConstant.FIELD_OWNER_ID, resolveAuditScopeValue(afterState, beforeState, BatchCopyConstant.METHOD_GET_OWNER_ID));
    AuditFieldDiffUtil.recordScopedAudit(auditTrailStoreProvider,
        AuditFieldDiffUtil.buildAuditRecord(AuditRecordBuildRequestDto.builder()
            .entityName(entityClass.getSimpleName()).entityId(entityId).action(action)
            .performedBy(actor).beforeState(beforeState).afterState(afterState).build()), scopeMeta);
    if (Objects.nonNull(frameworkContext)) {
      frameworkContext.publishEvent(event);
    }
    log.info(LogConstant.FINISH_METHOD, AopConstant.OP_AUDIT_TRAIL);
  }

  /** Resolves persisted tenant/owner metadata for hard-delete ACL verification. */
  public String resolveAuditScopeValue(
      final Map<String, String> afterState,
      final Map<String, String> beforeState,
      final String getterName) {
    final String key = resolveScopeFieldKey(getterName);
    final String afterVal = afterState.get(key);
    if (Objects.nonNull(afterVal)) {
      return afterVal;
    }
    final String beforeVal = beforeState.get(key);
    if (Objects.nonNull(beforeVal)) {
      return beforeVal;
    }
    if (!Objects.equals(getterName, BatchCopyConstant.METHOD_GET_TENANT_ID)) {
      return null;
    }
    if (TenantContextHolder.isTenantBound()) {
      return TenantContextHolder.getTenantId();
    }
    return null;
  }

  /** Maps reflective getter name to corresponding entity field key. */
  public String resolveScopeFieldKey(final String getterName) {
    if (Objects.equals(getterName, BatchCopyConstant.METHOD_GET_TENANT_ID)) {
      return BatchCopyConstant.FIELD_TENANT_ID;
    }
    return BatchCopyConstant.FIELD_OWNER_ID;
  }

  /** Inspects loaded non-static fields and populates snapshot values without lazy loading. */
  public void captureFieldSnapshots(final Object target, final Map<String, String> diffMap) {
    final Class<?> targetClass = target.getClass();
    final jakarta.persistence.PersistenceUtil persistenceUtil = Persistence.getPersistenceUtil();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      if (Modifier.isStatic(field.getModifiers())) {
        continue;
      }
      if (!persistenceUtil.isLoaded(target, field.getName())) {
        continue;
      }
      try {
        field.trySetAccessible();
        final Object val = field.get(target);
        if (Objects.nonNull(val)) {
          diffMap.put(field.getName(), AuditSnapshotMaskingUtil.formatSafeAuditValue(field, val));
        }
      } catch (final IllegalAccessException ex) {
        log.warn(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      }
    }
  }

  /** Resolves primary key UUID from result object, UUID argument, or payload entity on upsert. */
  public UUID resolveEntityId(final Object result, final Object[] args) {
    if (result instanceof BaseAuditEntity baseEntity) {
      return baseEntity.getId();
    }
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length <= CommonConstant.ONE) {
      return null;
    }
    if (args[CommonConstant.ONE] instanceof UUID uuid) {
      return uuid;
    }
    if (args[CommonConstant.ONE] instanceof BaseAuditEntity payloadEntity) {
      return payloadEntity.getId();
    }
    return null;
  }

  /** Maps service method name to standard audit action verb. */
  public String mapMethodToAction(final String methodName) {
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
      return AopConstant.AUDIT_ACTION_CREATE;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CLONE_ENTITY)) {
      return AopConstant.AUDIT_ACTION_CREATE;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_DELETE_BY_ID)) {
      return AopConstant.AUDIT_ACTION_DELETE;
    }
    return AopConstant.AUDIT_ACTION_UPDATE;
  }

  /** Extracts entity class from first argument. */
  public Class<?> extractEntityClass(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length == CommonConstant.ZERO) {
      return null;
    }
    if (args[CommonConstant.ZERO] instanceof Class<?> clazz) {
      return clazz;
    }
    return null;
  }

  /** Resolves username of active caller from Spring Security context. */
  public String resolveCurrentUsername() {
    return SecurityRuntimeBridge.getCurrentPrincipal();
  }

  /** Checks whether audit trailing is globally enabled. */
  public boolean isAuditTrailActive() {
    if (Objects.isNull(frameworkProperties)) {
      return false;
    }
    if (Objects.isNull(frameworkProperties.getAop())) {
      return false;
    }
    return frameworkProperties.getAop().isAuditTrailEnabled();
  }
}
