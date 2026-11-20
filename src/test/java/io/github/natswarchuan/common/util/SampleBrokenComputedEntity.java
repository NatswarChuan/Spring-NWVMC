package io.github.natswarchuan.common.util;

import io.github.natswarchuan.core.annotation.ComputedField;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * Invalid entity test fixture referencing missing {@code @ComputedField} source fields.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Setter
public class SampleBrokenComputedEntity {

  private BigDecimal unitPrice;

  @ComputedField(sourceFields = {"unitPrice", "nonExistentQty"})
  private BigDecimal lineTotal;
}
