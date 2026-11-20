package io.github.natswarchuan.core.controller;

/**
 * Pure Java master contract providing complete automatic CRUD, batch, keyset pagination, analytics,
 * CSV/JSONL export-import, workflow, AI, and sub-resource RESTful endpoints for any entity.
 *
 * <p>Composed from {@link AutoApiReadController}, {@link AutoApiEnterpriseController}, {@link
 * AutoWriteApi}, {@link AutoBatchApi}, and {@link AutoExportImportApi}. Implemented dynamically at
 * runtime by {@code ControllerProxyInvocationHandler} with zero compile-time Spring imports.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-06
 */
public interface AutoApiController<E>
    extends AutoApiReadController<E>,
        AutoApiEnterpriseController<E>,
        AutoWriteApi<E>,
        AutoBatchApi<E>,
        AutoExportImportApi<E> {}
