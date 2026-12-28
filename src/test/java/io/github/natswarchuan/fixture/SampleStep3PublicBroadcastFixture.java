package io.github.natswarchuan.fixture;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Non-tenant, non-owner-scoped fixture entity verifying anonymous detached {@link FieldSecurity}
 * masking on WebSocket broadcast topics.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Entity
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@EntitySecurity(
    readRoles = {"ROLE_USER", "ROLE_ADMIN"},
    writeRoles = {"ROLE_ADMIN"},
    deleteRoles = {"ROLE_ADMIN"})
public class SampleStep3PublicBroadcastFixture extends BaseAuditEntity {

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  private String internalSecret;

  private String plainTitle;
}
