package io.github.natswarchuan.core.policy.helper;


import io.github.natswarchuan.config.properties.HumanPolicyConfigurationProperties;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import io.github.natswarchuan.core.annotation.HumanPolicy;
import io.github.natswarchuan.core.policy.HumanPolicyDsl;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test suite verifying the Natural Language Policy Parser and Fluent DSL Engine.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public class HumanLanguagePolicyParserHelperTest {

  private HumanLanguagePolicyParserHelper parserHelper;
  private HumanPolicyRegistryHelper registryHelper;

  @BeforeEach
  public void setUp() {
    parserHelper = new HumanLanguagePolicyParserHelper();
    registryHelper = new HumanPolicyRegistryHelper(parserHelper, new HumanPolicyConfigurationProperties());
  }

  @Test
  @DisplayName("parsePolicy: successfully parses natural English lifecycle, security and masking")
  public void parsePolicy_WithNaturalEnglishStatements_ParsesAccurately() {
    final String lifecycleText = "Starts at CREATED. From CREATED can transition to PAID or CANCELLED. "
        + "From PAID can transition to SHIPPED. Allow deletion only when CREATED or CANCELLED.";
    final String securityText = "Allow read for USER, ADMIN. Allow write for ADMIN. Allow delete for SUPER_ADMIN.";
    final String maskingText = "Mask costPrice for USER with asterisks. Nullify patientSsn for non-ADMIN.";

    final String initial = parserHelper.extractInitialState(lifecycleText);
    assertThat(initial).isEqualTo("CREATED");

    final Map<String, Set<String>> transitions = parserHelper.extractTransitions(lifecycleText);
    assertThat(transitions).containsKey("CREATED");
    assertThat(transitions.get("CREATED")).contains("PAID", "CANCELLED");
    assertThat(transitions.get("PAID")).contains("SHIPPED");

    final Set<String> deletable = parserHelper.extractDeletableStates(lifecycleText);
    assertThat(deletable).contains("CREATED", "CANCELLED");

    final Set<String> readRoles = parserHelper.extractRolesForOperation(
        securityText,
        "allow read for",
        "can read"
    );
    assertThat(readRoles).contains(RoleConstant.ROLE_USER, RoleConstant.ROLE_ADMIN);

    final Set<String> writeRoles = parserHelper.extractRolesForOperation(
        securityText,
        "allow write for",
        "can write"
    );
    assertThat(writeRoles).contains(RoleConstant.ROLE_ADMIN);

    final Set<String> deleteRoles = parserHelper.extractRolesForOperation(
        securityText,
        "allow delete for",
        "can delete"
    );
    assertThat(deleteRoles).contains(RoleConstant.ROLE_SUPER_ADMIN);

    final Map<String, HumanFieldMaskPolicyDto> masks = parserHelper.extractMaskingPolicies(maskingText);
    assertThat(masks).containsKey("costPrice");
    assertThat(masks.get("costPrice").isNullifyInsteadOfMask()).isFalse();
    assertThat(masks).containsKey("patientSsn");
    assertThat(masks.get("patientSsn").isNullifyInsteadOfMask()).isTrue();
  }

  @Test
  @DisplayName("HumanPolicyDsl: builds fluent human-readable policy and registers in registry")
  public void humanPolicyDsl_FluentEnglishApi_BuildsAndRegisters() {
    final HumanPolicyDefinitionDto definition = HumanPolicyDsl.forEntity(SamplePolicyEntity.class)
        .startsAt("SUBMITTED")
        .whenStateIs("SUBMITTED").allowMovingTo("UNDERWRITING", "REJECTED")
        .whenStateIs("UNDERWRITING").allowMovingTo("APPROVED", "REJECTED")
        .allowDeletionOnlyWhenStateIs("SUBMITTED", "REJECTED")
        .allowViewingByRoles(RoleConstant.ROLE_USER, RoleConstant.ROLE_ADMIN)
        .allowModificationsByRoles(RoleConstant.ROLE_ADMIN)
        .allowDeletionByRoles(RoleConstant.ROLE_SUPER_ADMIN)
        .maskField("internalScore", RoleConstant.ROLE_ADMIN)
        .nullifyField("creditCardNumber", RoleConstant.ROLE_SUPER_ADMIN)
        .buildAndRegister(registryHelper);

    assertThat(definition).isNotNull();
    assertThat(definition.getEntityName()).isEqualTo("SamplePolicyEntity");
    assertThat(definition.getInitialState()).isEqualTo("SUBMITTED");

    assertThat(registryHelper.hasPolicy(SamplePolicyEntity.class)).isTrue();
    assertThat(registryHelper.isTransitionPermitted(SamplePolicyEntity.class, "SUBMITTED", "UNDERWRITING")).isTrue();
    assertThat(registryHelper.isTransitionPermitted(SamplePolicyEntity.class, "SUBMITTED", "APPROVED")).isFalse();
    assertThat(registryHelper.isDeletionPermitted(SamplePolicyEntity.class, "SUBMITTED")).isTrue();
    assertThat(registryHelper.isDeletionPermitted(SamplePolicyEntity.class, "UNDERWRITING")).isFalse();

    final HumanPolicySummaryDto summary = registryHelper.getPolicySummary(SamplePolicyEntity.class);
    assertThat(summary.getLifecycleSummary()).contains("SUBMITTED");
    assertThat(summary.getSecuritySummary()).contains(RoleConstant.ROLE_USER);
  }

  /** Sample dummy entity class for policy test assertions. */

}

