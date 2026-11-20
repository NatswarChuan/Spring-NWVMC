package io.github.natswarchuan.common.util;

import io.github.natswarchuan.core.annotation.HumanPolicy;
import lombok.Getter;
import lombok.Setter;

/**
 * Invalid entity test fixture declaring an empty {@link HumanPolicy}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Setter
@HumanPolicy
public class SampleEmptyPolicyEntity {

  private String id;
}
