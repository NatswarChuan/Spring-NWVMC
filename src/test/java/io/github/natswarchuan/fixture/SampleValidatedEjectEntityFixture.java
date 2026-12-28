package io.github.natswarchuan.fixture;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Fixture entity with Jakarta validation constraints, {@link MultiTenant}, and {@link
 * EntitySecurity} owner scoping for code ejection tests.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-28
 */
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@MultiTenant(tenantField = "tenantCode")
@EntitySecurity(ownerField = "creatorAccount")
public class SampleValidatedEjectEntityFixture extends BaseAuditEntity {

  private String tenantCode;
  private String creatorAccount;

  @NotBlank
  @Size(min = 2, max = 64)
  private String title;
}
