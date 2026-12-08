package io.github.natswarchuan.fixture;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import java.time.Instant;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Standalone Step 2B entity fixture combining {@link MultiTenant}, {@link FieldSecurity},
 * temporal/enum attributes, primitive numeric counters, and an optional self-reference cycle.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@MultiTenant(tenantField = "tenantId")
public class SampleStep2BEntityFixture extends BaseAuditEntity {

  private String tenantId;

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  private String internalNote;

  private SampleStep2BStatusEnum workflowStatus;
  private Instant occurredAt;
  private OffsetDateTime billedAt;
  private int primitiveIntCount;
  private long primitiveLongCount;
  private double primitiveDoubleScore;
  private SampleStep2BEntityFixture selfRef;
}
