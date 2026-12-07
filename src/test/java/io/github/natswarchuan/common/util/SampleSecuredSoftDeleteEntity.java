package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.EntitySecurity;

/**
 * Top-level soft-delete fixture annotated with {@link EntitySecurity} for predicate guard tests.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@EntitySecurity(readRoles = {RoleConstant.ROLE_USER, RoleConstant.ROLE_ADMIN})
public class SampleSecuredSoftDeleteEntity extends BaseAuditEntity {

  private String title;

  /**
   * Returns fixture title.
   *
   * @return title value
   */
  public String getTitle() {
    return this.title;
  }

  /**
   * Sets fixture title.
   *
   * @param title title value
   */
  public void setTitle(final String title) {
    this.title = title;
  }
}
