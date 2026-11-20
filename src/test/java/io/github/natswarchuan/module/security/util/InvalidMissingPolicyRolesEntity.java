package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.PolicyResource;
import io.github.natswarchuan.core.annotation.SecurityPolicyEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * Invalid RBAC policy fixture missing {@code @PolicyAllowedRoles} to verify Fail-Fast diagnostics.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@SecurityPolicyEntity
@Getter
@Setter
public class InvalidMissingPolicyRolesEntity {

  @PolicyResource private String resource;
}
