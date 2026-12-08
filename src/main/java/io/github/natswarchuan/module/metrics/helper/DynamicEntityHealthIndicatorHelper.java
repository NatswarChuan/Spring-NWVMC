package io.github.natswarchuan.module.metrics.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.EntityType;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java health indicator monitoring registered dynamic entities.
 *
 * <p>Contains zero compile-time Spring Boot Actuator imports, dynamically constructing Actuator Health reports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicEntityHealthIndicatorHelper {

  private final EntityManager entityManager;

  /**
   * Evaluates system health and returns reflective Actuator Health report or metadata map.
   *
   * @return Health instance or null
   */
  public Object health() {
    log.debug(LogConstant.START_METHOD, CommonConstant.STR_HEALTH);
    if (Objects.isNull(entityManager)) {
      return buildDownHealth(null);
    }

    try {
      verifyLightweightDatabaseConnectivity();
      final Set<EntityType<?>> entityTypes = entityManager.getMetamodel().getEntities();
      final List<String> entityNames = new ArrayList<>();
      for (final EntityType<?> type : entityTypes) {
        entityNames.add(type.getName());
      }
      final Object report = buildUpHealth(entityNames);
      log.debug(LogConstant.FINISH_METHOD, CommonConstant.STR_HEALTH);
      return report;
    } catch (final RuntimeException ex) {
      log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      return buildDownHealth(ex);
    }
  }

  /** Executes a lightweight {@code SELECT 1} liveness check when backed by a live Query. */
  public void verifyLightweightDatabaseConnectivity() {
    final jakarta.persistence.Query pingQuery =
        entityManager.createNativeQuery(MetricConstant.QUERY_HEALTH_PING);
    if (Objects.nonNull(pingQuery)) {
      pingQuery.getResultList();
    }
  }

  /**
   * Reflectively builds UP Health object with entity details.
   *
   * @param entityNames list of registered entity names
   * @return Health instance or null
   */
  public Object buildUpHealth(final List<String> entityNames) {
    try {
      final Class<?> healthClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ACTUATOR_HEALTH);
      final Method upMethod =
          ReflectionMetadataCacheUtil.resolveMethod(healthClass, CommonConstant.STR_UP);
      Object builder = upMethod.invoke(null);
      final Method withDetailMethod = ReflectionMetadataCacheUtil.resolveMethod(
          builder.getClass(), CommonConstant.STR_WITH_DETAIL, String.class, Object.class);
      builder = withDetailMethod.invoke(builder, MetricConstant.HEALTH_KEY_TOTAL_REGISTERED, entityNames.size());
      builder = withDetailMethod.invoke(builder, MetricConstant.HEALTH_KEY_ENTITIES, entityNames);
      final Method buildMethod =
          ReflectionMetadataCacheUtil.resolveMethod(builder.getClass(), CommonConstant.STR_BUILD);
      return buildMethod.invoke(builder);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_ACTUATOR_HEALTH_REFLECTION_UNAVAILAB, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Reflectively builds DOWN Health object.
   *
   * @param throwable cause or null
   * @return Health instance or null
   */
  public Object buildDownHealth(final Throwable throwable) {
    try {
      final Class<?> healthClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ACTUATOR_HEALTH);
      final Method downMethod =
          ReflectionMetadataCacheUtil.resolveMethod(healthClass, CommonConstant.STR_DOWN);
      final Object builder = downMethod.invoke(null);
      final Method buildMethod =
          ReflectionMetadataCacheUtil.resolveMethod(builder.getClass(), CommonConstant.STR_BUILD);
      return buildMethod.invoke(builder);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_ACTUATOR_HEALTH_REFLECTION_UNAVAILAB, ex.getMessage(), ex);
      return null;
    }
  }
}
