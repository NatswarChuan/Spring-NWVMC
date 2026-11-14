package io.github.natswarchuan.common.dto;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object providing a comprehensive, human-readable summary of
 * all active policies governing an entity.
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
public class HumanPolicySummaryDto implements Serializable {

  private static final long serialVersionUID = 1L;

  private String entityName;

  private String lifecycleSummary;

  private String securitySummary;

  private String dataPrivacySummary;

  @Builder.Default
  private List<String> activeRuleDescriptions = Collections.emptyList();
}

