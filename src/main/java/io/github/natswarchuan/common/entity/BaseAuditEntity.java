package io.github.natswarchuan.common.entity;

import io.github.natswarchuan.common.constant.DatabaseSchemaConstant;
import io.github.natswarchuan.common.constant.ValidationConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Pure JPA base audit entity class providing UUIDv7 (RFC 9562) primary key and lifecycle auditing.
 *
 * <p>Uses standard JPA {@link PrePersist} and {@link PreUpdate} callbacks without compile-time
 * Spring Data Auditing annotations, maintaining zero Spring dependency.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class BaseAuditEntity implements EntityBusinessLifecycle {

  @Id
  @EqualsAndHashCode.Include
  @Column(name = DatabaseSchemaConstant.COL_ID, nullable = false, updatable = false)
  private UUID id;

  @Column(name = DatabaseSchemaConstant.COL_CREATED_AT, nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = DatabaseSchemaConstant.COL_UPDATED_AT)
  private LocalDateTime updatedAt;

  @Column(
      name = DatabaseSchemaConstant.COL_CREATED_BY,
      updatable = false,
      length = ValidationConstant.MAX_CODE_LENGTH
  )
  private String createdBy;

  @Column(name = DatabaseSchemaConstant.COL_UPDATED_BY, length = ValidationConstant.MAX_CODE_LENGTH)
  private String updatedBy;

  @Builder.Default
  @Column(name = DatabaseSchemaConstant.COL_DELETED, nullable = false)
  private Boolean deleted = Boolean.FALSE;

  @Version
  @Column(name = DatabaseSchemaConstant.COL_VERSION)
  private Long version;

  /**
   * Automatically populates UUIDv7 identifier, initial timestamps, and creator on insert.
   */
  @PrePersist
  public void ensureUuidV7AndTimestamps() {
    if (Objects.isNull(this.id)) {
      this.id = UuidUtil.generateUuidV7();
    }
    if (Objects.isNull(this.createdAt)) {
      this.createdAt = LocalDateTime.now();
    }
    if (Objects.isNull(this.deleted)) {
      this.deleted = Boolean.FALSE;
    }
    if (Objects.isNull(this.createdBy)) {
      this.createdBy = SecurityRuntimeBridge.getCurrentPrincipal();
    }
  }

  /**
   * Automatically updates modification timestamp and updater on update.
   */
  @PreUpdate
  public void updateModificationAudit() {
    this.updatedAt = LocalDateTime.now();
    this.updatedBy = SecurityRuntimeBridge.getCurrentPrincipal();
  }
}
