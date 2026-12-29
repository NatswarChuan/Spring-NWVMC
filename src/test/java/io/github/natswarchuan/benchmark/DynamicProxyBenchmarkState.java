package io.github.natswarchuan.benchmark;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.benchmark.constant.BenchmarkConstant;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.helper.EscapeHatchDispatchHelper;
import io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Proxy;
import java.util.UUID;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

/**
 * Shared JMH trial state initializing the vanilla bean, cached {@link MethodHandle}, and live JDK
 * Dynamic Proxy backed by {@link ControllerProxyInvocationHandler}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@State(Scope.Benchmark)
public class DynamicProxyBenchmarkState {

  public BenchmarkTargetBean vanillaBean;
  public BenchmarkController dynamicProxy;
  public MethodHandle cachedMethodHandle;
  public UUID sampleEntityId;

  /** Initializes all benchmark targets and warms caches prior to measurement iterations. */
  @Setup(Level.Trial)
  public void setupTrialState() {
    this.vanillaBean = new BenchmarkTargetBean();
    this.sampleEntityId = UuidUtil.generateUuidV7();
    this.cachedMethodHandle =
        MethodHandleCacheUtil.resolveMethodHandle(
            BenchmarkTargetBean.class, BenchmarkConstant.METHOD_FORMAT_CODE, UUID.class);

    final BenchmarkRuntimeContext runtimeContext = new BenchmarkRuntimeContext(this.vanillaBean);
    final EscapeHatchDispatchHelper escapeHatchHelper =
        new EscapeHatchDispatchHelper(runtimeContext);
    final EntitySecurityEvaluatorHelper securityHelper = new EntitySecurityEvaluatorHelper(null);
    final ProxyInvocationDependenciesHelper dependencies =
        new ProxyInvocationDependenciesHelper(
            null,
            null,
            null,
            securityHelper,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            escapeHatchHelper,
            null);

    final ControllerProxyInvocationHandler<SampleAotEntity> invocationHandler =
        new ControllerProxyInvocationHandler<>(
            BenchmarkController.class, SampleAotEntity.class, dependencies);
    this.dynamicProxy =
        (BenchmarkController)
            Proxy.newProxyInstance(
                BenchmarkController.class.getClassLoader(),
                new Class<?>[] {BenchmarkController.class},
                invocationHandler);
  }
}
