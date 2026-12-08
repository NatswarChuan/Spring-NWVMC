package io.github.natswarchuan.fixture;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.module.webhook.annotation.EntityWebhook;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Top-level entity fixture configured with sparse webhook payload mode ({@code
 * includeFullPayload = false}).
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
@EntityWebhook(
    events = {"CREATED"},
    secretHeader = "X-Sparse-Sig",
    includeFullPayload = false)
public class SampleStep3SparseWebhookFixture extends BaseAuditEntity {

  private String code;

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  private String confidentialNote;
}
