package io.github.natswarchuan.common.util;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * Standalone top-level test fixture representing a child line item inside {@link
 * ComputedSumParentFixture}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Getter
@Setter
public class ComputedSumItemFixture {

  private BigDecimal lineAmount;

  /**
   * Initializes child item with line amount.
   *
   * @param lineAmount numeric item amount
   */
  public ComputedSumItemFixture(final BigDecimal lineAmount) {
    this.lineAmount = lineAmount;
  }
}

