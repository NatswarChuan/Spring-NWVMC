package io.github.natswarchuan.module.datasource.aspect;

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

/**
 * High-precedence AOP aspect intercepting {@link TargetDataSource} annotated methods
 * and managing thread-local datasource routing context.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@Aspect
@AutoComponent
@OrderPriority(1)
public class DataSourceRoutingAspect {

  /**
   * Intercepts execution of methods marked with {@link TargetDataSource}.
   *
   * @param joinPoint joint point descriptor
   * @param targetDataSource annotation instance
   * @return execution result
   * @throws Throwable when underlying method invocation fails
   */
  @Around("@annotation(targetDataSource) || @within(targetDataSource)")
  public Object routeDataSource(final ProceedingJoinPoint joinPoint, final TargetDataSource targetDataSource)
      throws Throwable {
    final String previousKey = DataSourceContextHolder.getDataSourceKey();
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

