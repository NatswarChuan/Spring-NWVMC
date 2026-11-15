package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.core.annotation.ComputedField;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link EntityComputedSumUtil} collection summation and boundary handling.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class EntityComputedSumUtilTest {

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldRejectUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<EntityComputedSumUtil> ctor =
        EntityComputedSumUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should aggregate child collection values plus addField minus subtractField")
  void shouldComputeCollectionSumFormula() throws NoSuchFieldException {
    final ComputedSumParentFixture parent = new ComputedSumParentFixture();
    parent.setItems(
        List.of(
            new ComputedSumItemFixture(new BigDecimal("100.50")),
            new ComputedSumItemFixture(new BigDecimal("49.50"))));
    parent.setDiscount(new BigDecimal("10.00"));
    parent.setShippingFee(new BigDecimal("5.00"));

    final Field targetField = ComputedSumParentFixture.class.getDeclaredField("netTotal");
    final ComputedField annotation = targetField.getAnnotation(ComputedField.class);
    EntityComputedSumUtil.computeCollectionSumFormula(targetField, annotation, parent);

    assertThat(parent.getNetTotal()).isEqualByComparingTo(new BigDecimal("145.00"));
  }

  @Test
  @DisplayName("Should return BigDecimal.ZERO cleanly for blank properties or empty collections")
  void shouldHandleBlankAndEmptyGuards() {
    final ComputedSumParentFixture parent = new ComputedSumParentFixture();
    assertThat(EntityComputedSumUtil.sumCollectionProperty(parent, "", "lineAmount"))
        .isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(EntityComputedSumUtil.sumCollectionProperty(parent, "items", ""))
        .isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(EntityComputedSumUtil.readDecimalProperty(parent, "  "))
        .isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(EntityComputedSumUtil.accumulateCollectionItems(List.of(), "lineAmount"))
        .isEqualByComparingTo(BigDecimal.ZERO);
  }
}

