package io.github.natswarchuan.module.studio.helper;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Top-level test fixture entity declaring custom {@code tenantField}, {@code ownerField}, and
 * {@code Long} Jakarta constraint metadata for verifying ejected source compilation.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@Entity
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@MultiTenant(tenantField = "merchantTenantId")
@EntitySecurity(ownerField = "sellerId")
public class SampleProtectedEjectEntity extends BaseAuditEntity {

  @NotBlank
  private String merchantTenantId;

  @NotBlank
  private String sellerId;

  @NotBlank
  private String title;

  @Min(0L)
  @Max(10_000_000_000L)
  private Long grossAmountCents;
}
