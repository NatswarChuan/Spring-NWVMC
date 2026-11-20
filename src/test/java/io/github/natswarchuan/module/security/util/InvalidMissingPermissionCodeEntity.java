package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.PermissionResource;
import io.github.natswarchuan.core.annotation.SecurityPermissionEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * Invalid RBAC permission fixture missing {@code @PermissionCode} to verify Fail-Fast diagnostics.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@SecurityPermissionEntity
@Getter
@Setter
public class InvalidMissingPermissionCodeEntity {

  @PermissionResource private String resource;
}
