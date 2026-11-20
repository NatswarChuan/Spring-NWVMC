package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.invoke.MethodHandle;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link MethodHandleCacheUtil}, {@link LambdaAccessorUtil}, and {@link
 * PureJavaBeanAccessorUtil} hot-path dispatch and guard clauses.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class MethodHandleCacheUtilTest {

  @Test
  public void resolveMethodHandle_ValidMethodAndCacheHit_ReturnsSameInvokeableHandle()
      throws Throwable {
    final UUID entityId = UuidUtil.generateUuidV7();
    final SampleLambdaTargetBean bean = new SampleLambdaTargetBean(entityId, "Widget");

    final MethodHandle first =
        MethodHandleCacheUtil.resolveMethodHandle(
            SampleLambdaTargetBean.class, "formatLabel", String.class);
    final MethodHandle second =
        MethodHandleCacheUtil.resolveMethodHandle(
            SampleLambdaTargetBean.class, "formatLabel", String.class);

    assertThat(first).isNotNull().isSameAs(second);
    final String result = (String) first.invoke(bean, "SKU-");
    assertThat(result).isEqualTo("SKU-Widget");
  }

  @Test
  public void resolveMethodHandle_GuardClausesAndMissingMethod_ReturnsNull() {
    assertThat(MethodHandleCacheUtil.resolveMethodHandle(null, "formatLabel")).isNull();
    assertThat(MethodHandleCacheUtil.resolveMethodHandle(SampleLambdaTargetBean.class, null))
        .isNull();
    assertThat(
            MethodHandleCacheUtil.resolveMethodHandle(
                SampleLambdaTargetBean.class, "nonExistentMethod"))
        .isNull();
  }

  @Test
  public void resolveConstructorHandle_ValidConstructor_InstantiatesWithoutReflection()
      throws Throwable {
    final UUID entityId = UuidUtil.generateUuidV7();
    final MethodHandle firstCtor =
        MethodHandleCacheUtil.resolveConstructorHandle(
            SampleLambdaTargetBean.class, UUID.class, String.class);
    final MethodHandle secondCtor =
        MethodHandleCacheUtil.resolveConstructorHandle(
            SampleLambdaTargetBean.class, UUID.class, String.class);

    assertThat(firstCtor).isNotNull().isSameAs(secondCtor);
    final SampleLambdaTargetBean instance =
        (SampleLambdaTargetBean) firstCtor.invoke(entityId, "Alpha");
    assertThat(instance.getId()).isEqualTo(entityId);
    assertThat(instance.getName()).isEqualTo("Alpha");
  }

  @Test
  public void resolveConstructorHandle_GuardClauses_ReturnsNull() {
    assertThat(MethodHandleCacheUtil.resolveConstructorHandle(null)).isNull();
    assertThat(
            MethodHandleCacheUtil.resolveConstructorHandle(
                SampleLambdaTargetBean.class, Long.class))
        .isNull();
  }

  @Test
  public void resolveFieldHandles_GetterAndSetter_ReadAndWritePrivateFieldViaMethodHandle()
      throws Throwable {
    final SampleLambdaTargetBean bean = new SampleLambdaTargetBean();
    final MethodHandle setterHandle =
        MethodHandleCacheUtil.resolveFieldSetterHandle(
            SampleLambdaTargetBean.class, "internalFieldOnly");
    final MethodHandle getterHandle =
        MethodHandleCacheUtil.resolveFieldGetterHandle(
            SampleLambdaTargetBean.class, "internalFieldOnly");

    assertThat(setterHandle).isNotNull();
    assertThat(getterHandle).isNotNull();
    setterHandle.invoke(bean, "SECRET_VAL");
    assertThat(bean.readInternalFieldOnlyForAssertion()).isEqualTo("SECRET_VAL");
    assertThat((String) getterHandle.invoke(bean)).isEqualTo("SECRET_VAL");
  }

  @Test
  public void resolveFieldHandles_GuardClauses_ReturnsNull() {
    assertThat(MethodHandleCacheUtil.resolveFieldGetterHandle(null, "id")).isNull();
    assertThat(
            MethodHandleCacheUtil.resolveFieldGetterHandle(SampleLambdaTargetBean.class, null))
        .isNull();
    assertThat(MethodHandleCacheUtil.resolveFieldSetterHandle(null, "id")).isNull();
    assertThat(
            MethodHandleCacheUtil.resolveFieldSetterHandle(SampleLambdaTargetBean.class, null))
        .isNull();
    assertThat(
            MethodHandleCacheUtil.resolveFieldGetterHandle(
                SampleLambdaTargetBean.class, "missingField"))
        .isNull();
  }

  @Test
  public void resolveLambdaAccessors_StringPrimitiveAndBoolean_BindAndCacheSafely() {
    final SampleLambdaTargetBean bean = new SampleLambdaTargetBean();
    final Function<SampleLambdaTargetBean, String> nameGetter =
        MethodHandleCacheUtil.resolveLambdaGetter(SampleLambdaTargetBean.class, "name");
    final Function<SampleLambdaTargetBean, String> cachedNameGetter =
        MethodHandleCacheUtil.resolveLambdaGetter(SampleLambdaTargetBean.class, "name");
    final BiConsumer<SampleLambdaTargetBean, String> nameSetter =
        MethodHandleCacheUtil.resolveLambdaSetter(SampleLambdaTargetBean.class, "name");
    final Function<SampleLambdaTargetBean, Integer> qtyGetter =
        MethodHandleCacheUtil.resolveLambdaGetter(SampleLambdaTargetBean.class, "quantity");
    final BiConsumer<SampleLambdaTargetBean, Integer> qtySetter =
        MethodHandleCacheUtil.resolveLambdaSetter(SampleLambdaTargetBean.class, "quantity");
    final Function<SampleLambdaTargetBean, Boolean> activeGetter =
        MethodHandleCacheUtil.resolveLambdaGetter(SampleLambdaTargetBean.class, "active");
    final BiConsumer<SampleLambdaTargetBean, Boolean> activeSetter =
        MethodHandleCacheUtil.resolveLambdaSetter(SampleLambdaTargetBean.class, "active");

    assertThat(nameGetter).isNotNull().isSameAs(cachedNameGetter);
    assertThat(nameSetter).isNotNull();
    assertThat(qtyGetter).isNotNull();
    assertThat(qtySetter).isNotNull();
    assertThat(activeGetter).isNotNull();
    assertThat(activeSetter).isNotNull();

    nameSetter.accept(bean, "FastOrder");
    qtySetter.accept(bean, 42);
    activeSetter.accept(bean, Boolean.TRUE);

    assertThat(nameGetter.apply(bean)).isEqualTo("FastOrder");
    assertThat(qtyGetter.apply(bean)).isEqualTo(42);
    assertThat(activeGetter.apply(bean)).isTrue();
  }

  @Test
  public void pureJavaBeanAccessorUtil_SetAndGetIncludingDirectField_WorksWithZeroReflection() {
    final SampleLambdaTargetBean bean = new SampleLambdaTargetBean();
    PureJavaBeanAccessorUtil.setPropertyValue(bean, "name", "Enterprise");
    PureJavaBeanAccessorUtil.setPropertyValue(bean, "quantity", 99);
    PureJavaBeanAccessorUtil.setPropertyValue(bean, "internalFieldOnly", "DirectMH");

    assertThat(PureJavaBeanAccessorUtil.getPropertyValue(bean, "name")).isEqualTo("Enterprise");
    assertThat(PureJavaBeanAccessorUtil.getPropertyValue(bean, "quantity")).isEqualTo(99);
    assertThat(PureJavaBeanAccessorUtil.getPropertyValue(bean, "internalFieldOnly"))
        .isEqualTo("DirectMH");
  }

  @Test
  @SuppressWarnings("unchecked")
  public void resolveMethodHandle_VarargsTarget_ReturnsFixedArityHandleSupportingArrayDispatch()
      throws Throwable {
    final SampleLambdaTargetBean bean = new SampleLambdaTargetBean();
    final String[] inputTags = new String[] {"security", "performance"};
    final MethodHandle varargsHandle =
        MethodHandleCacheUtil.resolveMethodHandle(
            SampleLambdaTargetBean.class, "collectVarargsTags", String[].class);

    assertThat(varargsHandle).isNotNull();
    assertThat(varargsHandle.isVarargsCollector()).isFalse();
    final List<String> result = (List<String>) varargsHandle.invoke(bean, inputTags);
    assertThat(result).containsExactly("security", "performance");
  }
}
