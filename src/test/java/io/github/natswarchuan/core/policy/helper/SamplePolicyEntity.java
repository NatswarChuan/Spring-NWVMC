package io.github.natswarchuan.core.policy.helper;

import io.github.natswarchuan.config.properties.HumanPolicyConfigurationProperties;
import static org.assertj.core.api.Assertions.assertThat;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import io.github.natswarchuan.core.annotation.HumanPolicy;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class SamplePolicyEntity {
  private String status;
}
