package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.SecurityUserRoleEntity;
import io.github.natswarchuan.core.annotation.UserRoleCode;
import io.github.natswarchuan.core.annotation.UserRoleSubject;
import io.github.natswarchuan.core.annotation.UserRoleTenantId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sample JPA user-role assignment entity fixture annotated with {@link SecurityUserRoleEntity}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Entity
@SecurityUserRoleEntity(enabled = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleRbacUserRoleEntity {

  @Id private UUID id;

  @UserRoleSubject private String username;

  @UserRoleCode private String roleCodes;

  @UserRoleTenantId private String tenantId;
}
