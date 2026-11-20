package io.github.natswarchuan.common.util;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Second-level composed meta-annotation wrapping {@link SampleComposedAdminSecurity} to verify
 * multi-hop recursive meta-annotation traversal.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SampleComposedAdminSecurity
public @interface SampleSecondHopAdminSecurity {
}
