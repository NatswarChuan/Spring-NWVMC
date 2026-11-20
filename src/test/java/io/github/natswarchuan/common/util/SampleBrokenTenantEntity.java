package io.github.natswarchuan.common.util;

import io.github.natswarchuan.core.annotation.MultiTenant;
import lombok.Getter;
import lombok.Setter;

/**
 * Invalid entity test fixture referencing a non-existent {@code tenantField}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Setter
@MultiTenant(tenantField = "missingTenantColumn")
public class SampleBrokenTenantEntity {

  private String id;
}
