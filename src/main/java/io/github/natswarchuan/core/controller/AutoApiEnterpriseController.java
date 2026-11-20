package io.github.natswarchuan.core.controller;

/**
 * Composable enterprise workflow and AI contract inherited by {@link AutoApiController}.
 *
 * <p>Aggregates {@link AutoWorkflowApi} and {@link AutoAiApi} while remaining modular and optional
 * for consumers needing only targeted capabilities.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public interface AutoApiEnterpriseController<E> extends AutoWorkflowApi<E>, AutoAiApi<E> {}
