package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.core.annotation.FieldSecurity;

/**
 * Top-level test fixture containing primitive fields protected by {@link FieldSecurity}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class SamplePrimitiveMaskTarget {

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  public int secretCount = 42;

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  public boolean secretActive = true;

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  public long secretPoints = 999L;

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"})
  public double secretMargin = 19.75d;
}
