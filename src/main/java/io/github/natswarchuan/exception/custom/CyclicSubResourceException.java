package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.exception.base.BaseBusinessException;

import io.github.natswarchuan.common.constant.ErrorConstant;
import java.util.List;
import lombok.Getter;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Exception thrown when a cyclic or recurring resource traversal is detected in a sub-resource path.
 * Protects the JVM runtime against StackOverflowError, resource starvation, and recursive DoS attacks.
 *
 * <p>HTTP Status Code: {@code 422 Unprocessable Entity}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
public class CyclicSubResourceException extends BaseBusinessException {

  private final String recurringResource;
  private final String fullTraversalPath;

  /**
   * Initializes cyclic sub-resource traversal exception.
   *
   * @param recurringResource the duplicated resource or relationship name (e.g. "products", "categories")
   * @param fullTraversalPath the complete raw sub-resource path where the cycle occurred
   */
  public CyclicSubResourceException(final String recurringResource, final String fullTraversalPath) {
    super(
        StandardHttpStatus.UNPROCESSABLE_ENTITY,
        ErrorConstant.ERR_CYCLIC_SUB_RESOURCE_DETECTED,
        List.of(recurringResource, fullTraversalPath)
    );
    this.recurringResource = recurringResource;
    this.fullTraversalPath = fullTraversalPath;
  }
}

