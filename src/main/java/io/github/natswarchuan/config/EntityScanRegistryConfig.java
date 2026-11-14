package io.github.natswarchuan.config;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import java.util.List;

/**
 * Ensures all core framework entity classes, including {@link io.github.natswarchuan.module.event.outbox.OutboxEvent},
 * are scanned and recognized by Hibernate across all consuming host applications.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@AutoConfigurationBean
public class EntityScanRegistryConfig {

  /**
   * Returns the list of base packages to register for JPA entity discovery.
   *
   * @return list of entity scan package names
   */
  public List<String> getEntityScanPackages() {
    return List.of(
        CommonConstant.BASE_SCAN_PACKAGE,
        BridgeConstant.PACKAGE_COM_EXAMPLE,
        BridgeConstant.PACKAGE_IO_GITHUB
    );
  }
}
