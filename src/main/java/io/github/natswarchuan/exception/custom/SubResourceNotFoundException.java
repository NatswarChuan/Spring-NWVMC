package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.exception.base.BaseBusinessException;

import io.github.natswarchuan.common.constant.ErrorConstant;
import java.util.List;
import lombok.Getter;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom Business Exception thrown when a requested nested sub-resource relationship
 * or traversal path segment cannot be resolved or does not exist on the target entity.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
public class SubResourceNotFoundException extends BaseBusinessException {

  private final String entityName;
  private final String subResourcePath;

  /**
   * Initializes a new SubResourceNotFoundException with HTTP 404 Not Found.
   *
   * @param entityName name of the root or parent entity
   * @param subResourcePath unresolved relationship segment or sub-resource path
   */
  public SubResourceNotFoundException(final String entityName, final String subResourcePath) {
    super(
        StandardHttpStatus.NOT_FOUND,
        ErrorConstant.ERR_SUB_RESOURCE_NOT_FOUND,
        List.of(entityName, subResourcePath)
    );
    this.entityName = entityName;
    this.subResourcePath = subResourcePath;
  }
}

