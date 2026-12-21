package io.github.natswarchuan.module.aop.aspect;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.AspectOrderConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AuditTrail;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.module.event.EntityAuditTrailEvent;
import io.github.natswarchuan.module.timetravel.provider.AuditTrailStoreProvider;
import io.github.natswarchuan.module.timetravel.util.AuditFieldDiffUtil;
import jakarta.annotation.Priority;
import jakarta.persistence.EntityManager;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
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

  @Around(
      "execution(* io.github.natswarchuan.core.service.DynamicEntityCrudService.create(..)) || "
          + "execution(* io.github.natswarchuan.core.service.DynamicEntityCrudService.update(..)) || "
          + "execution(* io.github.natswarchuan.core.service.DynamicEntityCrudService.deleteById(..))")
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
    dispatchAuditEvent(entityClass, methodName, result, args, beforeState);
    return result;
  }

  /** Captures existing entity state prior to UPDATE/DELETE when {@link EntityManager} is wired. */
  public Map<String, String> capturePreMutationState(
      final Class<?> entityClass, final String methodName, final Object[] args) {
    final Map<String, String> before = new HashMap<>();
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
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

  /** Backward-compatible 4-arg dispatcher delegating with an empty pre-mutation map. */
  public void dispatchAuditEvent(
      final Class<?> entityClass,
      final String methodName,
      final Object result,
      final Object[] args) {
    dispatchAuditEvent(entityClass, methodName, result, args, new HashMap<>());
  }

  /** Publishes domain event and stores real field diffs/tombstones for time-travel replay. */
  public void dispatchAuditEvent(
      final Class<?> entityClass,
      final String methodName,
      final Object result,
      final Object[] args,
      final Map<String, String> beforeState) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, AopConstant.OP_AUDIT_TRAIL, methodName);
    final String currentUsername = resolveCurrentUsername();
    final String action = mapMethodToAction(methodName);
    final UUID entityId = resolveEntityId(result, args);

    final Map<String, String> afterState = new HashMap<>();
    if (Objects.nonNull(result)) {
      captureFieldSnapshots(JpaProxyUnwrapUtil.unwrapIfProxy(result), afterState);
    }
    final EntityAuditTrailEvent event =
        EntityAuditTrailEvent.builder()
            .entityName(entityClass.getSimpleName())
            .entityId(entityId)
            .action(action)
            .changedBy(currentUsername)
            .changedFields(afterState)
            .timestamp(LocalDateTime.now())
            .build();
    if (Objects.nonNull(auditTrailStoreProvider)) {
      final EntityAuditRecordDto record =
          AuditFieldDiffUtil.buildAuditRecord(
              entityClass.getSimpleName(),
              entityId,
              action,
              currentUsername,
              beforeState,
              afterState);
      auditTrailStoreProvider.recordAudit(record);
    }
    if (Objects.nonNull(frameworkContext)) {
      frameworkContext.publishEvent(event);
    }
    log.info(LogConstant.FINISH_METHOD, AopConstant.OP_AUDIT_TRAIL);
  }

  /** Inspects object fields and populates snapshot representation into diff map. */
  public void captureFieldSnapshots(final Object target, final Map<String, String> diffMap) {
    final Class<?> targetClass = target.getClass();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      try {
        field.trySetAccessible();
        final Object val = field.get(target);
        if (Objects.nonNull(val)) {
          diffMap.put(field.getName(), val.toString());
        }
      } catch (final IllegalAccessException ex) {
        log.warn(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      }
    }
  }

  /** Resolves primary key UUID from either result object or input arguments. */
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
    return null;
  }

  /** Maps service method name to standard audit action verb. */
  public String mapMethodToAction(final String methodName) {
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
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
