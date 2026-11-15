package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure stateless formatting utility producing human-readable summaries from compiled {@link
 * HumanPolicyDefinitionDto} policy rules.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class HumanLanguagePolicySummaryUtil {

  private HumanLanguagePolicySummaryUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Builds a human-readable summary DTO from a compiled policy definition.
   *
   * @param definition compiled policy definition
   * @return summary DTO
   */
  public static HumanPolicySummaryDto generateHumanReadableSummary(
      final HumanPolicyDefinitionDto definition) {
    final String lifecycleSummary = buildLifecycleSummary(definition);
    final String securitySummary = buildSecuritySummary(definition);
    final String dataPrivacySummary = buildDataPrivacySummary(definition);
    final List<String> descriptions = new ArrayList<>();
    descriptions.add(lifecycleSummary);
    descriptions.add(securitySummary);
    descriptions.add(dataPrivacySummary);
    return HumanPolicySummaryDto.builder()
        .entityName(definition.getEntityName())
        .lifecycleSummary(lifecycleSummary)
        .securitySummary(securitySummary)
        .dataPrivacySummary(dataPrivacySummary)
        .activeRuleDescriptions(descriptions)
        .build();
  }

  /**
   * Formats the lifecycle section of a human-readable policy summary.
   *
   * @param definition compiled policy definition
   * @return lifecycle description text
   */
  public static String buildLifecycleSummary(final HumanPolicyDefinitionDto definition) {
    final StringBuilder builder = new StringBuilder();
    builder
        .append(CommonConstant.STR_ENTITY_LIFECYCLE_COMMENCES_IN)
        .append(definition.getInitialState())
        .append(CommonConstant.STR_SYMBOL_13);
    for (final Map.Entry<String, Set<String>> entry :
        definition.getAllowedTransitions().entrySet()) {
      builder
          .append(CommonConstant.STR_FROM_2)
          .append(entry.getKey())
          .append(CommonConstant.STR_ALLOWED_TRANSITIONS_ARE)
          .append(entry.getValue())
          .append(CommonConstant.STR_SYMBOL_14);
    }
    if (!definition.getDeletableStates().isEmpty()) {
      builder
          .append(CommonConstant.STR_DELETION_IS_STRICTLY_RESTRICTED_TO_S)
          .append(definition.getDeletableStates())
          .append(CommonConstant.DOT_SEPARATOR);
    }
    return builder.toString();
  }

  /**
   * Formats the security access section of a human-readable policy summary.
   *
   * @param definition compiled policy definition
   * @return security description text
   */
  public static String buildSecuritySummary(final HumanPolicyDefinitionDto definition) {
    final StringBuilder builder = new StringBuilder();
    builder
        .append(CommonConstant.STR_READ_ACCESS_AUTHORIZED_FOR_ROLES)
        .append(definition.getReadRoles())
        .append(CommonConstant.STR_SYMBOL_14);
    builder
        .append(CommonConstant.STR_WRITE_UPDATE_AUTHORIZED_FOR)
        .append(definition.getWriteRoles())
        .append(CommonConstant.STR_SYMBOL_14);
    builder
        .append(CommonConstant.STR_DELETION_AUTHORIZED_FOR)
        .append(definition.getDeleteRoles())
        .append(CommonConstant.DOT_SEPARATOR);
    return builder.toString();
  }

  /**
   * Formats the data privacy and field masking section of a policy summary.
   *
   * @param definition compiled policy definition
   * @return data privacy description text
   */
  public static String buildDataPrivacySummary(final HumanPolicyDefinitionDto definition) {
    if (definition.getFieldMasks().isEmpty()) {
      return CommonConstant.STR_NO_SENSITIVE_FIELD_DATA_MASKING_CONF;
    }
    final StringBuilder builder = new StringBuilder();
    for (final Map.Entry<String, HumanFieldMaskPolicyDto> entry :
        definition.getFieldMasks().entrySet()) {
      builder
          .append(CommonConstant.STR_ATTRIBUTE)
          .append(entry.getKey())
          .append(CommonConstant.STR_IS_PROTECTED_FOR_ROLES)
          .append(entry.getValue().getViewRoles())
          .append(CommonConstant.STR_SYMBOL_14);
    }
    return builder.toString();
  }
}

