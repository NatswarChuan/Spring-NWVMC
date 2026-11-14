package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when an entity class cannot be dynamically resolved from a controller proxy (HTTP 500).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
public class EntityResolutionException extends BaseBusinessException {

  private final String controllerName;

  /**
   * Initializes a new entity resolution exception.
   *
   * @param controllerName name of the controller interface for which entity resolution failed
   */
  public EntityResolutionException(final String controllerName) {
    super(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        ErrorConstant.ERR_ENTITY_RESOLUTION,
        List.of(controllerName)
    );
    this.controllerName = controllerName;
  }
}
