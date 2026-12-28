package io.github.natswarchuan.module.datasource.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.datasource.annotation.TargetDataSource;
import io.github.natswarchuan.module.datasource.annotation.TargetDatabasePlatform;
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
    final String annotatedKey = resolveMethodDataSourceKey(method);
    if (Objects.nonNull(annotatedKey)) {
      return annotatedKey;
    }
    if (isReadOperation) {
      return DataSourceConstant.DATASOURCE_REPLICA;
    }
    return DataSourceConstant.DATASOURCE_PRIMARY;
  }

  /**
   * Resolves explicit {@link TargetDataSource} or {@code @Transactional(readOnly)} routing metadata
   * from a controller or service method.
   *
   * @param method method descriptor
   * @return resolved datasource key or {@code null} if unannotated
   */
  public String resolveMethodDataSourceKey(final Method method) {
    if (Objects.isNull(method)) {
      return null;
    }
    final TargetDataSource methodAnnotation = method.getAnnotation(TargetDataSource.class);
    if (Objects.nonNull(methodAnnotation)) {
      return methodAnnotation.value();
    }
    final TargetDatabasePlatform platformMethod = method.getAnnotation(TargetDatabasePlatform.class);
    if (Objects.nonNull(platformMethod)) {
      return platformMethod.cluster();
    }
    final String classCluster = resolveClassPlatformCluster(method.getDeclaringClass());
    if (Objects.nonNull(classCluster)) {
      return classCluster;
    }
    for (final Annotation annotation : method.getAnnotations()) {
      final String resolved = resolveTransactionalDataSourceKey(annotation);
      if (Objects.nonNull(resolved)) {
        return resolved;
      }
    }
    return null;
  }

  /** Resolves class-level {@link TargetDatabasePlatform#cluster()} when declared. */
  public String resolveClassPlatformCluster(final Class<?> declaringClass) {
    if (Objects.isNull(declaringClass)) {
      return null;
    }
    final TargetDatabasePlatform platformClass =
        declaringClass.getAnnotation(TargetDatabasePlatform.class);
    if (Objects.isNull(platformClass)) {
      return null;
    }
    return platformClass.cluster();
  }

  /**
   * Resolves routing key from a {@code @Transactional} annotation when present.
   *
   * @param annotation candidate method annotation
   * @return datasource key or {@code null} if not {@code @Transactional}
   */
  public String resolveTransactionalDataSourceKey(final Annotation annotation) {
    final String name = annotation.annotationType().getSimpleName();
    if (!Objects.equals(name, CommonConstant.STR_TRANSACTIONAL)) {
      return null;
    }
    final boolean readOnly = AnnotationReflectionUtil.getBooleanAttribute(
        annotation, CommonConstant.STR_READ_ONLY, false);
    if (readOnly) {
      return DataSourceConstant.DATASOURCE_REPLICA;
    }
    return DataSourceConstant.DATASOURCE_PRIMARY;
  }
}

