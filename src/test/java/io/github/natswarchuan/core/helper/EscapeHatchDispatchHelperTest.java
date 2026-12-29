package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.controller.AutoApiReadController;
import io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler;
import io.github.natswarchuan.core.proxy.helper.ControllerProxyReadDispatcherHelper;
import io.github.natswarchuan.core.proxy.helper.ControllerProxyWriteDispatcherHelper;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.service.DynamicEntityAnalyticsWorkflowService;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying Stage 2 Escape Hatch dispatching through both {@link
 * EscapeHatchDispatchHelper} and {@link ControllerProxyInvocationHandler}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class EscapeHatchDispatchHelperTest {

  @Test
  public void testResolveEffectiveDefaultMethodForGenericBridgeAndDirectMethod()
      throws NoSuchMethodException {
    final RuntimeContext ctx = mock(RuntimeContext.class);
    final EscapeHatchDispatchHelper helper = new EscapeHatchDispatchHelper(ctx);
    final Method superCountMethod = AutoApiReadController.class.getMethod("count", Map.class);

    final Method effective =
        helper.resolveEffectiveDefaultMethod(SampleEscapeHatchController.class, superCountMethod);

    assertThat(effective).isNotNull();
    assertThat(effective.isDefault()).isTrue();
    assertThat(effective.getDeclaringClass()).isEqualTo(SampleEscapeHatchController.class);
    assertThat(helper.resolveEffectiveDefaultMethod(SampleEscapeHatchController.class, null))
        .isNull();
  }

  @Test
  public void testInvokeServiceOverrideByClassAndBeanName() throws Throwable {
    final RuntimeContext ctx = mock(RuntimeContext.class);
    final SampleOverrideServiceBean overrideBean = new SampleOverrideServiceBean();
    when(ctx.getBean(SampleOverrideServiceBean.class)).thenReturn(overrideBean);
    when(ctx.getBean("sampleOverrideBean")).thenReturn(overrideBean);
    final EscapeHatchDispatchHelper helper = new EscapeHatchDispatchHelper(ctx);

    final UUID sampleId = UuidUtil.generateUuidV7();
    final Method getByIdMethod = SampleEscapeHatchController.class.getMethod("getById", UUID.class);
    final Object result =
        helper.invokeServiceOverride(
            SampleEscapeHatchController.class, getByIdMethod, new Object[] {sampleId});

    assertThat(result).isInstanceOf(ApiResponse.class);
    final ApiResponse<?> apiResponse = (ApiResponse<?>) result;
    assertThat(apiResponse.getData()).isInstanceOf(SampleAotEntity.class);
    final SampleAotEntity entity = (SampleAotEntity) apiResponse.getData();
    assertThat(entity.getCode()).isEqualTo("OVERRIDE-" + sampleId);

    final Method pingMethod = SampleEscapeHatchController.class.getMethod("pingOverride");
    final Object pingResult =
        helper.invokeServiceOverride(SampleEscapeHatchController.class, pingMethod, null);
    assertThat(((ApiResponse<?>) pingResult).getData()).isEqualTo("override-pong");
  }

  @Test
  public void testResolveActiveServiceOverrideRespectsMethodOptOutAndConventionalBean()
      throws Throwable {
    final RuntimeContext ctx = mock(RuntimeContext.class);
    final SampleOverrideServiceBean conventionalBean = new SampleOverrideServiceBean();
    when(ctx.containsBean("sampleTypeOverrideControllerServiceOverride")).thenReturn(true);
    when(ctx.getBean("sampleTypeOverrideControllerServiceOverride")).thenReturn(conventionalBean);
    final EscapeHatchDispatchHelper helper = new EscapeHatchDispatchHelper(ctx);

    final Method optedOutGetById =
        SampleTypeOverrideController.class.getMethod("getById", UUID.class);
    assertThat(helper.resolveActiveServiceOverride(SampleTypeOverrideController.class, optedOutGetById))
        .isNull();

    final Method superGetAll = AutoApiReadController.class.getMethod("getAll", Map.class);
    final ServiceOverride classLevelOverride =
        helper.resolveActiveServiceOverride(SampleTypeOverrideController.class, superGetAll);
    assertThat(classLevelOverride).isNotNull();

    final UUID sampleId = UuidUtil.generateUuidV7();
    final Method superGetById = AutoApiReadController.class.getMethod("getById", UUID.class);
    final ServiceOverride superOverride =
        helper.resolveActiveServiceOverride(SampleEscapeHatchController.class, superGetById);
    assertThat(superOverride).isNotNull();

    final Method missingBeanMethod = SampleEscapeHatchController.class.getMethod("pingOverride");
    assertThatThrownBy(
            () ->
                helper.invokeServiceOverride(
                    SampleEscapeHatchController.class, missingBeanMethod, null))
        .isInstanceOf(InvalidConfigurationException.class);

    when(ctx.getBean(SampleOverrideServiceBean.class)).thenReturn(conventionalBean);
    final Method failChecked =
        SampleEscapeHatchController.class.getMethod("failCheckedOverride", UUID.class);
    assertThatThrownBy(
            () ->
                helper.invokeServiceOverride(
                    SampleEscapeHatchController.class, failChecked, new Object[] {sampleId}))
        .isInstanceOf(IOException.class)
        .hasMessageContaining("checked-io-failure-" + sampleId);
  }

  @Test
  public void testControllerProxyInvocationHandlerRoutesDefaultAndServiceOverrideBeforeCrud() {
    final RuntimeContext ctx = mock(RuntimeContext.class);
    final SampleOverrideServiceBean overrideBean = new SampleOverrideServiceBean();
    when(ctx.getBean(SampleOverrideServiceBean.class)).thenReturn(overrideBean);
    final EscapeHatchDispatchHelper escapeHatchHelper = new EscapeHatchDispatchHelper(ctx);

    final DynamicEntityCrudService crudService = mock(DynamicEntityCrudService.class);
    final ControllerProxyReadDispatcherHelper readDispatcher =
        mock(ControllerProxyReadDispatcherHelper.class);
    final ControllerProxyWriteDispatcherHelper writeDispatcher =
        mock(ControllerProxyWriteDispatcherHelper.class);
    final EntitySecurityEvaluatorHelper securityHelper = mock(EntitySecurityEvaluatorHelper.class);
    final ProxyInvocationDependenciesHelper deps =
        new ProxyInvocationDependenciesHelper(
            crudService,
            mock(DynamicEntityAnalyticsWorkflowService.class),
            null,
            securityHelper,
            null,
            null,
            null,
            null,
            null,
            null,
            readDispatcher,
            writeDispatcher,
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

    final ControllerProxyInvocationHandler<SampleAotEntity> handler =
        new ControllerProxyInvocationHandler<>(
            SampleEscapeHatchController.class, SampleAotEntity.class, deps);
    final SampleEscapeHatchController proxy =
        (SampleEscapeHatchController)
            Proxy.newProxyInstance(
                SampleEscapeHatchController.class.getClassLoader(),
                new Class<?>[] {SampleEscapeHatchController.class},
                handler);

    final ApiResponse<Long> countResponse = proxy.count(Map.of());
    assertThat(countResponse.getData()).isEqualTo(99L);
    assertThat(proxy.greetDefault("dev")).isEqualTo("hello-dev");

    final UUID entityId = UuidUtil.generateUuidV7();
    final ApiResponse<SampleAotEntity> overrideResponse = proxy.getById(entityId);
    assertThat(overrideResponse.getData().getCode()).isEqualTo("OVERRIDE-" + entityId);

    verify(securityHelper).evaluateSecurity(SampleAotEntity.class, "getById");
    verify(readDispatcher, never()).dispatchRead(any(), any(), any());
    verify(crudService, never()).findById(any(), any());
  }
}
