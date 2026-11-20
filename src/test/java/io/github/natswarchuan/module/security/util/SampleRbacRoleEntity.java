package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.RoleCode;
import io.github.natswarchuan.core.annotation.RoleName;
import io.github.natswarchuan.core.annotation.RolePermissions;
import io.github.natswarchuan.core.annotation.SecurityRoleEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.Set;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sample JPA role entity fixture annotated with {@link SecurityRoleEntity}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Entity
@SecurityRoleEntity(cacheTtlSeconds = 30L)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleRbacRoleEntity {

  @Id private UUID id;

  @RoleCode private String code;

  @RoleName private String name;

  @RolePermissions private Set<SampleRbacPermissionEntity> permissions;
}
