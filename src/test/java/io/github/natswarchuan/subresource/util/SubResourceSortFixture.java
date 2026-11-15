package io.github.natswarchuan.subresource.util;

import lombok.Getter;
import lombok.Setter;

/**
 * Standalone top-level test fixture representing a sortable sub-resource item.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Getter
@Setter
public class SubResourceSortFixture {

  private String title;
  private Integer priority;

  /**
   * Initializes sortable fixture with title and numeric priority.
   *
   * @param title item title
   * @param priority numeric sort priority
   */
  public SubResourceSortFixture(final String title, final Integer priority) {
    this.title = title;
    this.priority = priority;
  }
}

