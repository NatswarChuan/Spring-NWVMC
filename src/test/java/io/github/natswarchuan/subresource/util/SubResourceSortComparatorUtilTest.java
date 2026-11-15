package io.github.natswarchuan.subresource.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link SubResourceSortComparatorUtil} ascending, descending, null-safe,
 * and property extraction behaviors.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class SubResourceSortComparatorUtilTest {

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldRejectUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<SubResourceSortComparatorUtil> ctor =
        SubResourceSortComparatorUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should read comparable properties safely and reject unknown property names")
  void shouldReadComparableFieldSafely() {
    final SubResourceSortFixture item = new SubResourceSortFixture("Alpha", 10);
    assertThat(SubResourceSortComparatorUtil.readComparableField(item, "priority")).isEqualTo(10);
    assertThat(SubResourceSortComparatorUtil.readComparableField(item, "missingProp")).isNull();
  }

  @Test
  @DisplayName("Should compare ascending, descending, and null boundary values deterministically")
  void shouldCompareFieldValuesWithDirectionAndNulls() {
    assertThat(SubResourceSortComparatorUtil.compareFieldValues(10, 20, false)).isNegative();
    assertThat(SubResourceSortComparatorUtil.compareFieldValues(10, 20, true)).isPositive();
    assertThat(SubResourceSortComparatorUtil.compareFieldValues(null, null, false)).isZero();
    assertThat(SubResourceSortComparatorUtil.compareFieldValues(null, "B", false)).isPositive();
    assertThat(SubResourceSortComparatorUtil.compareFieldValues(null, "B", true)).isNegative();
    assertThat(SubResourceSortComparatorUtil.applyDirectionSign(5, false)).isEqualTo(5);
    assertThat(SubResourceSortComparatorUtil.applyDirectionSign(5, true)).isEqualTo(-5);
  }
}

