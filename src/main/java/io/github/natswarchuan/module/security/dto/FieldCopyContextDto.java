package io.github.natswarchuan.module.security.dto;

import java.lang.reflect.Field;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating single-field copy and masking traversal context.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class FieldCopyContextDto {

  /** Field descriptor being copied or inspected. */
  private final Field field;

  /** Source object instance. */
  private final Object source;

  /** Detached destination copy object. */
  private final Object copy;

  /** Active detached copy recursion state. */
  private final DetachedCopyStateDto copyState;

  /** Active field masking traversal state. */
  private final FieldMaskingTraversalDto maskingState;
}
