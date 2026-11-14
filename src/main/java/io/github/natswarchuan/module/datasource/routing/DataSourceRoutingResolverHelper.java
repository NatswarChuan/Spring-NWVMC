package io.github.natswarchuan.module.datasource.routing;

import io.github.natswarchuan.common.util.AnnotationReflectionHelper;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.datasource.annotation.TargetDataSource;
import io.github.natswarchuan.module.datasource.constant.DataSourceConstant;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java helper determining appropriate datasource routing key based on method annotations,
 * transaction read-only attributes, and operation semantics.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
public final class DataSourceRoutingResolverHelper {

  /**
   * Resolves target datasource key for given execution context.
   *
   * @param method method descriptor
   * @param isReadOperation indicator whether operation is read-only
   * @return resolved datasource routing key (PRIMARY or REPLICA)
   */
  public String resolveTargetDataSource(final Method method, final boolean isReadOperation) {
    if (Objects.nonNull(method)) {
      final TargetDataSource methodAnnotation = method.getAnnotation(TargetDataSource.class);
      if (Objects.nonNull(methodAnnotation)) {
        return methodAnnotation.value();
      }
      for (final Annotation annotation : method.getAnnotations()) {
        final String name = annotation.annotationType().getSimpleName();
        if (Objects.equals(name, "Transactional")) {
          final boolean readOnly = AnnotationReflectionHelper.getBooleanAttribute(annotation, "readOnly", false);
          if (readOnly) {
            return DataSourceConstant.DATASOURCE_REPLICA;
          }
          return DataSourceConstant.DATASOURCE_PRIMARY;
        }
      }
    }

    if (isReadOperation) {
      return DataSourceConstant.DATASOURCE_REPLICA;
    }
    return DataSourceConstant.DATASOURCE_PRIMARY;
  }
}

