package io.github.natswarchuan.subresource.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * State container holding intermediate traversal result across recursive segments.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class SubResourceTraversalStateDto {

  private Object currentTarget;
  private boolean collection;
  private int totalElements;
}

