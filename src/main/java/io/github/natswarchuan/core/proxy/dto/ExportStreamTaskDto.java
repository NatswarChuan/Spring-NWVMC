package io.github.natswarchuan.core.proxy.dto;

import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.VirtualThreadContextSnapshotDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Encapsulates streaming export inputs and captured request-thread contexts for S107-compliant
 * async {@code StreamingResponseBody} execution.
 *
 * @param <E> target entity type
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class ExportStreamTaskDto<E> {

  private Class<E> entityClass;
  private DynamicQueryRequestDto securedDto;
  private ProxyInvocationDependenciesHelper dependencies;
  private VirtualThreadContextSnapshotDto contextSnapshot;
}
