package io.github.natswarchuan.module.aop.aspect;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoCacheable;
import io.github.natswarchuan.module.datasource.annotation.TargetDataSource;
import io.github.natswarchuan.module.datasource.constant.DataSourceConstant;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Top-level test fixture combining class-level and method-level {@link TargetDataSource} with
 * {@link AutoCacheable} to verify Spring AOP advisor sorting relative to {@code
 * ExposeInvocationInterceptor}.
 */
@TargetDataSource(DataSourceConstant.DATASOURCE_REPLICA)
public class DataSourceCacheOrderingFixture {

  private final AtomicInteger invocationCounter = new AtomicInteger();

  /**
   * Resolves the active datasource routing key under both {@link TargetDataSource} and {@link
   * AutoCacheable}.
   *
   * @param code cache discriminator key
   * @return composite datasource, code, and invocation sequence string
   */
  @TargetDataSource(DataSourceConstant.DATASOURCE_REPLICA)
  @AutoCacheable(value = {CacheConstant.CACHE_ENTITY_BY_ID}, key = "#code")
  public String resolveActiveSource(final String code) {
    final int sequence = invocationCounter.incrementAndGet();
    return DataSourceContextHolder.getDataSourceKey()
        + CommonConstant.COLON_SEPARATOR
        + code
        + CommonConstant.COLON_SEPARATOR
        + sequence;
  }

  /**
   * Returns total uncached target invocations executed so far.
   *
   * @return invocation count
   */
  public int getInvocationCount() {
    return invocationCounter.get();
  }
}
