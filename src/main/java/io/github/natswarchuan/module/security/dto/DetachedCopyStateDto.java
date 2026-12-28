package io.github.natswarchuan.module.security.dto;

import io.github.natswarchuan.common.constant.CommonConstant;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceUtil;
import java.util.IdentityHashMap;
import lombok.Getter;

/**
 * Parameter object carrying shared traversal state during detached response graph copying.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-08
 */
@Getter
public final class DetachedCopyStateDto {

  private final IdentityHashMap<Object, Object> visited = new IdentityHashMap<>();
  private final PersistenceUtil persistenceUtil = Persistence.getPersistenceUtil();
  private int depth;

  /** Increments active recursion depth counter. */
  public void enterNode() {
    this.depth = this.depth + CommonConstant.ONE;
  }

  /** Decrements active recursion depth counter. */
  public void exitNode() {
    if (this.depth > CommonConstant.ZERO) {
      this.depth = this.depth - CommonConstant.ONE;
    }
  }
}
