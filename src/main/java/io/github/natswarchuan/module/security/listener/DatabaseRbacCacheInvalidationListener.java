package io.github.natswarchuan.module.security.listener;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.security.helper.DynamicDatabaseRbacProviderHelper;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Pure Java domain event listener automatically evicting database RBAC authority caches whenever any
 * annotated RBAC entity is created, updated, or deleted.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@AutoComponent
@RequiredArgsConstructor
public class DatabaseRbacCacheInvalidationListener {

  private final DynamicDatabaseRbacProviderHelper rbacProviderHelper;

  /**
   * Invalidates cached DB RBAC authorities if the mutated domain event originates from an RBAC
   * entity.
   *
   * @param event committed or emitted domain entity event
   */
  public void onEntityDomainEvent(final BaseEntityEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    TransactionRuntimeBridge.executeAfterCommit(
        () -> this.rbacProviderHelper.onEntityMutation(event.getEntityClass()));
  }
}
