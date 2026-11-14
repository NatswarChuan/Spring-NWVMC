package io.github.natswarchuan.common.dto;

import io.github.natswarchuan.common.constant.PolicyConstant;
import java.io.Serializable;
import java.util.Collections;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating attribute-level data privacy and masking policy.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HumanFieldMaskPolicyDto implements Serializable {

  private static final long serialVersionUID = 1L;

  private String fieldName;

  @Builder.Default
  private Set<String> viewRoles = Collections.emptySet();

  @Builder.Default
  private String maskPattern = PolicyConstant.DEFAULT_MASK_PATTERN;

  @Builder.Default
  private boolean nullifyInsteadOfMask = false;
}

