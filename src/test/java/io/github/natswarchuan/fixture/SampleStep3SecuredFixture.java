package io.github.natswarchuan.fixture;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.annotation.UniqueField;
import io.github.natswarchuan.module.webhook.annotation.EntityWebhook;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Top-level secured JPA entity fixture carrying {@link MultiTenant}, {@link EntitySecurity}, {@link
 * UniqueField}, {@link FieldSecurity}, JPA associations, and {@link EntityWebhook}.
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
    readRoles = {"ROLE_USER", "ROLE_ADMIN"},
    writeRoles = {"ROLE_ADMIN"},
    deleteRoles = {"ROLE_ADMIN"})
@EntityWebhook(
    events = {"CREATED", "STATE_CHANGED"},
    secretHeader = "X-Custom-Sig")
public class SampleStep3SecuredFixture extends BaseAuditEntity {

  private String tenantId;
  private String ownerUsername;

  @UniqueField private String skuCode;

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  private String internalSecret;

  private String plainTitle;
  private SampleStep3ChildFixture childRef;

  @OneToMany private List<SampleStep3ChildFixture> items;
}
