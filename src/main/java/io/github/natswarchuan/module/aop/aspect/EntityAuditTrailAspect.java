package io.github.natswarchuan.module.aop.aspect;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.event.EntityAuditTrailEvent;
import io.github.natswarchuan.core.annotation.AuditTrail;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;

/**
 * Aspect capturing entity mutations (CREATE, UPDATE, DELETE) on entities annotated
 * with {@link AuditTrail} and publishing structured {@link EntityAuditTrailEvent} domain events.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@Aspect
@AutoComponent
@RequiredArgsConstructor
public class EntityAuditTrailAspect {

  private final RuntimeContext frameworkContext;
  private final ControllerToApiProperties frameworkProperties;

  /**
   * Around advice intercepting CRUD service creation, updates, and deletions.
   *
   * @param joinPoint join point execution context
   * @return result of target execution
   * @throws Throwable when underlying method throws
   */
  @Around("execution(* io.github.natswarchuan.core.service.DynamicEntityCrudService.create(..)) || "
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

    final AuditTrail annotation = entityClass.getAnnotation(AuditTrail.class);
    if (Objects.isNull(annotation)) {
      return joinPoint.proceed();
    }

    final String methodName = joinPoint.getSignature().getName();
    final Object result = joinPoint.proceed();

    dispatchAuditEvent(entityClass, methodName, result, args);
    return result;
  }

  /**
   * Dispatches audit domain event based on intercepted CRUD operation name.
   *
   * @param entityClass target entity type
   * @param methodName intercepted service method
   * @param result invocation result
   * @param args method invocation arguments
   */
  public void dispatchAuditEvent(
      final Class<?> entityClass,
      final String methodName,
      final Object result,
      final Object[] args) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, AopConstant.OP_AUDIT_TRAIL, methodName);
    final String currentUsername = resolveCurrentUsername();
    final String action = mapMethodToAction(methodName);
    final UUID entityId = resolveEntityId(result, args);

    final Map<String, String> fieldDiffs = new HashMap<>();
    if (Objects.nonNull(result)) {
      captureFieldSnapshots(result, fieldDiffs);
    }

    final EntityAuditTrailEvent event = EntityAuditTrailEvent.builder()
        .entityName(entityClass.getSimpleName())
        .entityId(entityId)
        .action(action)
        .changedBy(currentUsername)
        .changedFields(fieldDiffs)
        .timestamp(LocalDateTime.now())
        .build();

    if (Objects.nonNull(frameworkContext)) {
      frameworkContext.publishEvent(event);
    }
    log.info(LogConstant.FINISH_METHOD, AopConstant.OP_AUDIT_TRAIL);
  }

  /**
   * Inspects object fields and populates snapshot representation into diff map.
   *
   * @param target object instance
   * @param diffMap target map receiving field string values
   */
  public void captureFieldSnapshots(final Object target, final Map<String, String> diffMap) {
    final Class<?> targetClass = target.getClass();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      try {
        final Object val = field.get(target);
        if (Objects.nonNull(val)) {
          diffMap.put(field.getName(), val.toString());
        }
      } catch (final IllegalAccessException ex) {
        log.warn(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      }
    }
  }

  /**
   * Resolves primary key UUID from either result object or input arguments.
   *
   * @param result invocation result
   * @param args invocation arguments
   * @return resolved UUID, or null
   */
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

  /**
   * Maps service method name to standard audit action verb.
   *
   * @param methodName service method name
   * @return action verb
   */
  public String mapMethodToAction(final String methodName) {
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
      return AopConstant.AUDIT_ACTION_CREATE;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_DELETE_BY_ID)) {
      return AopConstant.AUDIT_ACTION_DELETE;
    }
    return AopConstant.AUDIT_ACTION_UPDATE;
  }

  /**
   * Extracts entity class from first argument.
   *
   * @param args method arguments
   * @return entity class if valid
   */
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

  /**
   * Resolves username of active caller from Spring Security context.
   *
   * @return caller username or anonymous
   */
  public String resolveCurrentUsername() {
    return SecurityRuntimeBridge.getCurrentPrincipal();
  }

  /**
   * Checks whether audit trailing is globally enabled.
   *
   * @return {@code true} if active
   */
  public boolean isAuditTrailActive() {
    if (Objects.isNull(frameworkProperties.getAop())) {
      return false;
    }
    return frameworkProperties.getAop().isAuditTrailEnabled();
  }
}
