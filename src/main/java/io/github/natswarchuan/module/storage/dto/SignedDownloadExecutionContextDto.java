package io.github.natswarchuan.module.storage.dto;

import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper;
import io.github.natswarchuan.module.storage.service.FileStorageService;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable context carrier bundling dependencies for signed local download verification.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignedDownloadExecutionContextDto {

  /** Target file storage service delegate. */
  private FileStorageService storageService;

  /** Active framework properties holding local storage signing secret. */
  private ControllerToApiProperties frameworkProperties;

  /** Optional metrics helper recording verification allow/deny counts. */
  private ClusterAndFeatureMetricsHelper metricsHelper;
}
