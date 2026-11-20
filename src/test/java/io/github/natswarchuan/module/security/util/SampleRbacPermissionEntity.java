package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.PermissionAction;
import io.github.natswarchuan.core.annotation.PermissionCode;
import io.github.natswarchuan.core.annotation.PermissionFieldMask;
import io.github.natswarchuan.core.annotation.PermissionResource;
import io.github.natswarchuan.core.annotation.SecurityPermissionEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sample JPA permission entity fixture annotated with {@link SecurityPermissionEntity}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Entity
@SecurityPermissionEntity(cacheTtlSeconds = 30L)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleRbacPermissionEntity {

  @Id private UUID id;

  @PermissionCode private String code;

  @PermissionResource private String resource;

  @PermissionAction private String action;

  @PermissionFieldMask private String fieldMasks;
}
