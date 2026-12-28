package io.github.natswarchuan.subresource.dto;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating root lookup and query parameters for nested sub-resource traversal.
 *
 * @param <E> root entity type
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class SubResourceTraversalRequestDto<E> {

  /** Root entity class. */
  private final Class<E> rootEntityClass;

  /** UUIDv7 primary key of the root entity. */
  private final UUID rootId;

  /** Current HTTP servlet request carrying wildcard traversal path. */
  private final HttpServletRequest request;

  /** Query parameters for pagination, sorting, and filtering. */
  private final Map<String, String> queryParams;
}
