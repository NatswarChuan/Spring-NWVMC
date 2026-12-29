package io.github.natswarchuan.module.security.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.SecurityConstant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying fail-closed intersection semantics introduced in {@code 0.1.7} for {@link
 * EntitySecurityPolicyMergeUtil}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class EntitySecurityPolicyMerge017Test {

  @Test
  @DisplayName("Intersects non-empty roles and emits deny marker when intersection is empty")
  public void testStrictRoleIntersection() {
    assertThat(
            EntitySecurityPolicyMergeUtil.resolveMergedRoles(
                new String[] {"ROLE_ADMIN", "ROLE_AUDITOR"},
                new String[] {"ROLE_AUDITOR", "ROLE_FINANCE"}))
        .containsExactly("ROLE_AUDITOR");

    assertThat(
            EntitySecurityPolicyMergeUtil.resolveMergedRoles(
                new String[] {"ROLE_ADMIN"}, new String[] {"ROLE_USER"}))
        .containsExactly(SecurityConstant.DENY_UNMATCHED_ROLE_MARKER);

    assertThat(
            EntitySecurityPolicyMergeUtil.resolveMergedRoles(
                new String[] {"ROLE_ADMIN"}, new String[0]))
        .containsExactly("ROLE_ADMIN");

    assertThat(
            EntitySecurityPolicyMergeUtil.resolveMergedRoles(
                new String[0], new String[] {"ROLE_USER"}))
        .containsExactly("ROLE_USER");
  }
}
