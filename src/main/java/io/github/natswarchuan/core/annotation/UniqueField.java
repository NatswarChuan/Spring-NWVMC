package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Designates an entity property as a unique business key evaluated across active records ({@code deleted = false}).
 *
 * <p>The framework automatically queries and enforces uniqueness constraints prior to executing
 * {@code POST}, {@code PUT}, and {@code PATCH} operations, returning {@code HTTP 409 Conflict} upon collisions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface UniqueField {
}
