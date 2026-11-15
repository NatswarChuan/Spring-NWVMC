package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.core.annotation.ComputedField;
import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Standalone top-level test fixture declaring a collection-sum {@link ComputedField}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Getter
@Setter
public class ComputedSumParentFixture {

  private List<ComputedSumItemFixture> items;
  private BigDecimal discount;
  private BigDecimal shippingFee;

  @ComputedField(
      operation = EnterpriseOperationConstant.COMPUTE_SUM_COLLECTION,
      collectionField = "items",
      itemField = "lineAmount",
      subtractField = "discount",
      addField = "shippingFee")
  private BigDecimal netTotal;
}

