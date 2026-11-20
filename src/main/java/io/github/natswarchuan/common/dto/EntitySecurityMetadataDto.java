package io.github.natswarchuan.common.dto;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Descriptor storing pre-computed, cached entity security rules and role boundaries.
 * Eliminates runtime reflection overhead on HTTP execution hot paths.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class EntitySecurityMetadataDto {

  private boolean hasSecurityAnnotation;
  private boolean permitAll;
  private String[] readRoles;
  private String[] writeRoles;
  private String[] deleteRoles;
  private String[] permissions;

  /**
   * Resolves the required roles based on operation type name.
   *
   * @param methodName target method descriptor name
   * @param isRead whether the operation is a read operation
   * @param isDelete whether the operation is a deletion operation
   * @return array of required roles
   */
  public String[] resolveRolesForMethod(
      final String methodName,
      final boolean isRead,
      final boolean isDelete) {
    if (isDelete) {
      return deleteRoles;
    }
    if (isRead) {
      return readRoles;
    }
    return writeRoles;
  }
}
