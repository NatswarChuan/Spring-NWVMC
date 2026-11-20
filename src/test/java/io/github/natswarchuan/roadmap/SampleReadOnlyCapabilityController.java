package io.github.natswarchuan.roadmap;

import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.controller.AutoReadApi;
import io.github.natswarchuan.core.helper.SampleDiffRecord;
import io.github.natswarchuan.module.schema.util.SampleZodEntity;
import io.github.natswarchuan.testapp.entity.Product;

/**
 * Sample least-privilege controller interface extending only {@link AutoReadApi} with optional DTO
 * contracts configured for proxy contract unit verification.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
@AutoRestController(
    readDto = SampleDiffRecord.class,
    createDto = SampleZodEntity.class,
    updateDto = SampleZodEntity.class)
public interface SampleReadOnlyCapabilityController extends AutoReadApi<Product> {}
