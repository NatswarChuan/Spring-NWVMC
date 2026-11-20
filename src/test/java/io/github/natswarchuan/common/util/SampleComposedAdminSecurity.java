package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * First-level composed meta-annotation carrying {@link EntitySecurity} roles and permissions.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@EntitySecurity(
    readRoles = {TestSecurityRbacConstant.ROLE_AUDITOR},
    writeRoles = {TestSecurityRbacConstant.ROLE_ADMIN},
    deleteRoles = {TestSecurityRbacConstant.ROLE_SUPER_ADMIN},
    permissions = {
      TestSecurityRbacConstant.PERM_ORDER_READ,
      TestSecurityRbacConstant.PERM_ORDER_EXPORT
    })
public @interface SampleComposedAdminSecurity {
}
