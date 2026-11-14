package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when a requested entity cannot be found by its identifier (HTTP 404 Not Found).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
public class ResourceNotFoundException extends BaseBusinessException {

  private final String entityName;
  private final String identifier;

  /**
   * Initializes a new resource not found exception.
   *
   * @param entityName name of the missing entity
   * @param identifier unique identifier that was not found
   */
  public ResourceNotFoundException(final String entityName, final String identifier) {
    super(
        StandardHttpStatus.NOT_FOUND,
        ErrorConstant.ERR_RESOURCE_NOT_FOUND,
        List.of(entityName, identifier, ErrorConstant.MSG_RESOURCE_NOT_FOUND)
    );
    this.entityName = entityName;
    this.identifier = identifier;
  }
}
