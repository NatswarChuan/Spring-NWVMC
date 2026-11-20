package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying recursive composed meta-annotation resolution and safe boundary guards in
 * {@link AnnotationReflectionUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class AnnotationReflectionUtilMetaAnnotationTest {

  @Test
  @DisplayName("findAnnotation resolves EntitySecurity recursively across two meta-annotation hops")
  public void findAnnotation_ResolvesMultiHopMetaAnnotation() {
    final EntitySecurity resolved =
        AnnotationReflectionUtil.findAnnotation(
            SampleComposedSecuredEntity.class, EntitySecurity.class);

    assertThat(resolved).isNotNull();
    assertThat(resolved.readRoles()).containsExactly(TestSecurityRbacConstant.ROLE_AUDITOR);
    assertThat(resolved.writeRoles()).containsExactly(TestSecurityRbacConstant.ROLE_ADMIN);
    assertThat(resolved.deleteRoles()).containsExactly(TestSecurityRbacConstant.ROLE_SUPER_ADMIN);
    assertThat(resolved.permissions())
        .containsExactly(
            TestSecurityRbacConstant.PERM_ORDER_READ,
            TestSecurityRbacConstant.PERM_ORDER_EXPORT);
  }

  @Test
  @DisplayName("findAnnotation returns null when target class lacks annotation or inputs are null")
  public void findAnnotation_MissingOrNullInputs_ReturnsNull() {
    final EntitySecurity missing =
        AnnotationReflectionUtil.findAnnotation(
            SamplePlainUnsecuredEntity.class, EntitySecurity.class);
    final EntitySecurity nullTarget =
        AnnotationReflectionUtil.findAnnotation(null, EntitySecurity.class);
    final EntitySecurity nullType =
        AnnotationReflectionUtil.findAnnotation(SampleComposedSecuredEntity.class, null);

    assertThat(missing).isNull();
    assertThat(nullTarget).isNull();
    assertThat(nullType).isNull();
  }

  @Test
  @DisplayName("hasAnnotation returns true for direct meta-annotation target and handles nulls")
  public void hasAnnotation_DirectMetaAnnotationAndNullGuards() {
    final boolean directMetaFound =
        AnnotationReflectionUtil.hasAnnotation(
            SampleComposedAdminSecurity.class, EntitySecurity.class.getName());
    final boolean missingFound =
        AnnotationReflectionUtil.hasAnnotation(
            SamplePlainUnsecuredEntity.class, EntitySecurity.class.getName());

    assertThat(directMetaFound).isTrue();
    assertThat(missingFound).isFalse();
    assertThat(AnnotationReflectionUtil.hasAnnotation(SampleComposedAdminSecurity.class, null))
        .isFalse();
  }
}
