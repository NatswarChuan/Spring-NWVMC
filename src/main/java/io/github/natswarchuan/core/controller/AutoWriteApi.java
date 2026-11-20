package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoDelete;
import io.github.natswarchuan.core.annotation.AutoPatch;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoPut;
import io.github.natswarchuan.core.annotation.AutoVariable;
import jakarta.validation.Valid;
import java.util.UUID;

/**
 * Composable single-record mutation capability exposing create, upsert, update, patch, delete, and
 * soft-delete restore REST operations.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface AutoWriteApi<E> {

  /**
   * Creates a new entity with auditing, UUIDv7 generation, and lifecycle callbacks.
   *
   * @param entity entity payload
   * @return created entity
   */
  @AutoPost
  ApiResponse<E> create(@Valid @AutoBody E entity);

  /**
   * Upserts a single entity record by unique key or primary key.
   *
   * @param entity entity payload
   * @return created or updated entity
   */
  @AutoPost(ApiEndpointConstant.PATH_UPSERT)
  ApiResponse<E> upsert(@Valid @AutoBody E entity);

  /**
   * Updates an existing entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @param entity updated entity payload
   * @return updated entity
   */
  @AutoPut(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> update(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id, @Valid @AutoBody E entity);

  /**
   * Partially updates an existing entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @param entity updated entity payload
   * @return updated entity
   */
  @AutoPatch(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> patch(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id, @AutoBody E entity);

  /**
   * Soft-deletes or permanently removes an entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @return empty response
   */
  @AutoDelete(ApiEndpointConstant.PATH_ID)
  ApiResponse<Void> deleteById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);

  /**
   * Restores a soft-deleted entity record.
   *
   * @param id UUIDv7 identifier
   * @return restored entity
   */
  @AutoPost(ApiEndpointConstant.PATH_RESTORE_ID)
  ApiResponse<E> restoreById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);
}
