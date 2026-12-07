package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.AutoCode;
import io.github.natswarchuan.core.annotation.ComputedField;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Top-level test entity fixture combining {@link MultiTenant}, {@link EntitySecurity}, {@link
 * AutoCode}, {@link ComputedField}, and primitive/boxed attributes for merge guard verification.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@MultiTenant(tenantField = "orgId")
@EntitySecurity(ownerField = "ownerAccount")
public class SampleProtectedEntityFixture extends BaseAuditEntity {

  private String orgId;
  private String ownerAccount;

  @AutoCode(prefix = "PRM-")
  private String code;

  @ComputedField(operation = "MULTIPLY", sourceFields = {"price", "qty"})
  private BigDecimal computedTotal;

  private String title;
  private int primitiveStock;
  private boolean primitiveEnabled;
  private Integer boxedStock;
  private Boolean boxedEnabled;
}
