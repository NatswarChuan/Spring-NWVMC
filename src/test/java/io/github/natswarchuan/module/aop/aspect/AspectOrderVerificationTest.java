package io.github.natswarchuan.module.aop.aspect;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.AspectOrderConstant;
import io.github.natswarchuan.module.datasource.aspect.DataSourceRoutingAspect;
import io.github.natswarchuan.module.datasource.constant.DataSourceConstant;
import io.github.natswarchuan.module.lock.aspect.DistributedLockAspect;
import io.github.natswarchuan.module.storage.service.impl.FileStorageServiceImpl;
import java.lang.reflect.Method;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.config.AopConfigUtils;
import org.springframework.aop.interceptor.ExposeInvocationInterceptor;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.OrderUtils;

/**
 * Verifies deterministic Spring {@link Order} precedence across framework AOP aspects and confirms
 * {@link FileStorageServiceImpl} holds no database transaction boundary during external I/O.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class AspectOrderVerificationTest {

  @Test
  @DisplayName("Framework aspects execute in strict DataSource -> Lock -> Idempotency -> AutoCache -> Tx order")
  public void aspectOrderAnnotations_AreStrictlyOrderedBeforeTransactional() {
    final Integer dsOrder = OrderUtils.getOrder(DataSourceRoutingAspect.class);
    final Integer lockOrder = OrderUtils.getOrder(DistributedLockAspect.class);
    final Integer idempOrder = OrderUtils.getOrder(IdempotencyAspect.class);
    final Integer cacheOrder = OrderUtils.getOrder(AutoCacheAspect.class);
    final Integer profilingOrder = OrderUtils.getOrder(ExecutionProfilingAspect.class);
    final Integer auditOrder = OrderUtils.getOrder(EntityAuditTrailAspect.class);

    assertThat(dsOrder).isEqualTo(AspectOrderConstant.ORDER_DATASOURCE_ROUTING);
    assertThat(dsOrder).isGreaterThan(ExposeInvocationInterceptor.INSTANCE.getOrder());
    assertThat(lockOrder).isEqualTo(AspectOrderConstant.ORDER_DISTRIBUTED_LOCK);
    assertThat(idempOrder).isEqualTo(AspectOrderConstant.ORDER_IDEMPOTENCY);
    assertThat(cacheOrder).isEqualTo(AspectOrderConstant.ORDER_AUTO_CACHE);
    assertThat(profilingOrder).isEqualTo(AspectOrderConstant.ORDER_EXECUTION_PROFILING);
    assertThat(auditOrder).isEqualTo(AspectOrderConstant.ORDER_AUDIT_TRAIL);

    assertThat(dsOrder).isLessThan(lockOrder);
    assertThat(lockOrder).isLessThan(idempOrder);
    assertThat(idempOrder).isLessThan(cacheOrder);
    assertThat(cacheOrder).isLessThan(profilingOrder);
    assertThat(profilingOrder).isLessThan(auditOrder);
    assertThat(auditOrder).isLessThan(Ordered.LOWEST_PRECEDENCE);
  }

  @Test
  @DisplayName("AspectJ auto-proxy chain keeps ExposeInvocationInterceptor ahead of @TargetDataSource")
  public void dataSourceAndAutoCacheAspects_ExecuteCleanlyAfterExposeInvocationInterceptor() {
    try (final AnnotationConfigApplicationContext context =
        new AnnotationConfigApplicationContext()) {
      final BeanDefinitionRegistry registry = (BeanDefinitionRegistry) context.getBeanFactory();
      AopConfigUtils.registerAspectJAnnotationAutoProxyCreatorIfNecessary(registry);
      AopConfigUtils.forceAutoProxyCreatorToUseClassProxying(registry);
      context.register(
          DataSourceRoutingAspect.class,
          AutoCacheAspect.class,
          DataSourceCacheOrderingFixture.class);
      context.refresh();

      final DataSourceCacheOrderingFixture fixture =
          context.getBean(DataSourceCacheOrderingFixture.class);
      final String first = fixture.resolveActiveSource("ALPHA");
      final String second = fixture.resolveActiveSource("ALPHA");

      assertThat(first).isEqualTo(DataSourceConstant.DATASOURCE_REPLICA + ":ALPHA:1");
      assertThat(second).isEqualTo(first);
      assertThat(fixture.getInvocationCount()).isEqualTo(1);
    }
  }

  @Test
  @DisplayName("FileStorageServiceImpl does not hold JDBC transactions across storage I/O")
  public void fileStorageServiceImpl_HasNoTransactionalAnnotations() {
    assertThat(
            FileStorageServiceImpl.class.isAnnotationPresent(
                org.springframework.transaction.annotation.Transactional.class))
        .isFalse();
    assertThat(
            FileStorageServiceImpl.class.isAnnotationPresent(
                jakarta.transaction.Transactional.class))
        .isFalse();
    for (final Method method : FileStorageServiceImpl.class.getDeclaredMethods()) {
      assertThat(
              method.isAnnotationPresent(
                  org.springframework.transaction.annotation.Transactional.class))
          .isFalse();
      assertThat(method.isAnnotationPresent(jakarta.transaction.Transactional.class)).isFalse();
    }
  }
}
