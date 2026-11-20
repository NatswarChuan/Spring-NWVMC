package io.github.natswarchuan.core.controller;

/**
 * Pure Java composite read, keyset, analytics, and schema introspection contract inherited by
 * {@link AutoApiController}.
 *
 * <p>Composed from single-capability interfaces ({@link AutoReadApi}, {@link AutoKeysetApi}, {@link
 * AutoAnalyticsApi}, {@link AutoSchemaApi}) so consumers can either inherit full read capabilities
 * or compose fine-grained interfaces directly.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public interface AutoApiReadController<E>
    extends AutoReadApi<E>, AutoKeysetApi<E>, AutoAnalyticsApi<E>, AutoSchemaApi<E> {}
