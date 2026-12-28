package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.BatchCopyConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ValidationConstant;
import jakarta.validation.constraints.Min;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for nested sub-resource navigation and discovery.
 *
 * <p>Enables fine-grained opt-in control for enterprise systems with 100+ entities,
 * preventing endpoint explosion and excessive routing overhead.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-11-07
 */
@Getter
@Setter
public final class SubResourceRoutingProperties {

  /**
   * Global toggle for nested sub-resource navigation.
   * Defaults to {@code false} so only entities with {@code @EnableNestedSubResource}
   * or listed in {@link #enabledEntities} are registered.
   */
  private boolean enabledByDefault = false;

  /**
   * Whitelist of entity class names or simple names allowed for nested sub-resource exploration.
   */
  private List<String> enabledEntities = new ArrayList<>();

  /** Maximum traversal segment depth permitted per nested sub-resource request. */
  @Min(value = CommonConstant.ONE, message = ValidationConstant.MSG_VALUE_POSITIVE_OR_ZERO)
  private int maxDepth = BatchCopyConstant.MAX_SUBRESOURCE_DEPTH;

  /** Maximum collection size expanded in memory during nested sub-resource traversal. */
  @Min(value = CommonConstant.ONE, message = ValidationConstant.MSG_VALUE_POSITIVE_OR_ZERO)
  private int maxCollectionSize = BatchCopyConstant.MAX_SUBRESOURCE_COLLECTION_SIZE;
}

