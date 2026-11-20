package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.PolicyAction;
import io.github.natswarchuan.core.annotation.PolicyAllowedRoles;
import io.github.natswarchuan.core.annotation.PolicyEffect;
import io.github.natswarchuan.core.annotation.PolicyResource;
import io.github.natswarchuan.core.annotation.SecurityPolicyEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sample JPA policy rule entity fixture annotated with {@link SecurityPolicyEntity}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Entity
@SecurityPolicyEntity(priority = 10)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleRbacPolicyEntity {

  @Id private UUID id;

  @PolicyResource private String resource;

  @PolicyAction private String action;

  @PolicyAllowedRoles private String allowedRoles;

  @PolicyEffect private String effect;
}
