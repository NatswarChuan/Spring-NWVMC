package io.github.natswarchuan.fixture;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Top-level child JPA entity fixture with tenant, owner RLS, and field-level masking metadata.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Entity
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@MultiTenant(tenantField = "tenantId")
@EntitySecurity(
    ownerField = "ownerUsername",
    readRoles = {"ROLE_USER", "ROLE_ADMIN"})
public class SampleStep3ChildFixture extends BaseAuditEntity {

  private String tenantId;
  private String ownerUsername;

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  private String secretNote;

  private String label;
}
