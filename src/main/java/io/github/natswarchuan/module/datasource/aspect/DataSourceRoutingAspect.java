package io.github.natswarchuan.module.datasource.aspect;

import io.github.natswarchuan.common.constant.AspectOrderConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.OrderPriority;
import io.github.natswarchuan.module.datasource.annotation.TargetDataSource;
import io.github.natswarchuan.module.datasource.constant.DataSourceConstant;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;

/**
 * High-precedence AOP aspect intercepting {@link TargetDataSource} annotated methods and classes
 * and managing thread-local datasource routing context.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@Slf4j
@Aspect
@AutoComponent
@Order(AspectOrderConstant.ORDER_DATASOURCE_ROUTING)
@OrderPriority(1)
public class DataSourceRoutingAspect {

  /**
   * Intercepts execution of methods directly marked with {@link TargetDataSource}.
   *
   * @param joinPoint join point descriptor
   * @param targetDataSource method-level annotation instance
   * @return execution result
   * @throws Throwable when underlying method invocation fails
   */
  @Around("@annotation(targetDataSource)")
  public Object routeDataSource(
      final ProceedingJoinPoint joinPoint, final TargetDataSource targetDataSource)
      throws Throwable {
    return executeWithTargetDataSource(joinPoint, targetDataSource);
  }

  /**
   * Intercepts execution of methods inside classes marked with {@link TargetDataSource} when no
   * method-level override annotation is declared.
   *
   * @param joinPoint join point descriptor
   * @param targetDataSource class-level annotation instance
   * @return execution result
   * @throws Throwable when underlying method invocation fails
   */
  @Around(
      "@within(targetDataSource) &&"
          + " !@annotation(io.github.natswarchuan.module.datasource.annotation.TargetDataSource)")
  public Object routeClassDataSource(
      final ProceedingJoinPoint joinPoint, final TargetDataSource targetDataSource)
      throws Throwable {
    return executeWithTargetDataSource(joinPoint, targetDataSource);
  }

  /**
   * Binds the resolved datasource routing key onto {@link DataSourceContextHolder} for the
   * duration of the intercepted invocation and restores the previous key afterwards.
   *
   * @param joinPoint join point descriptor
   * @param targetDataSource annotation instance
   * @return execution result
   * @throws Throwable when underlying method invocation fails
   */
  public Object executeWithTargetDataSource(
      final ProceedingJoinPoint joinPoint, final TargetDataSource targetDataSource)
      throws Throwable {
    final String previousKey = DataSourceContextHolder.peekDataSourceKey();
    final String targetKey = resolveDataSourceKey(targetDataSource);
    DataSourceContextHolder.setDataSourceKey(targetKey);
    try {
      return joinPoint.proceed();
    } finally {
      restorePreviousKey(previousKey);
    }
  }

  /**
   * Resolves target datasource key from annotation.
   *
   * @param annotation annotation instance
   * @return resolved key string
   */
  public String resolveDataSourceKey(final TargetDataSource annotation) {
    if (Objects.nonNull(annotation)) {
      return annotation.value();
    }
    return DataSourceConstant.DATASOURCE_PRIMARY;
  }

  /**
   * Restores previous datasource key or clears context.
   *
   * @param previousKey previous routing key
   */
  public void restorePreviousKey(final String previousKey) {
    if (Objects.nonNull(previousKey)) {
      DataSourceContextHolder.setDataSourceKey(previousKey);
      return;
    }
    DataSourceContextHolder.clear();
  }
}
