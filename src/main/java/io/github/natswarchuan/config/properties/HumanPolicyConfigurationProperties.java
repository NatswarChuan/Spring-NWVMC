package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.HumanEntityPolicyEntryDto;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties class mapping human-language business policies
 * declared in application.yml or application.properties under {@code spring-nwvmc.human-policies}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@AutoConfigurationBean(prefix = CommonConstant.CONFIG_PREFIX_HUMAN_POLICY)
@ConfigurationProperties(prefix = CommonConstant.CONFIG_PREFIX_HUMAN_POLICY)
public class HumanPolicyConfigurationProperties {

  /**
   * Map of entity name (simple class name or fully-qualified) to natural language policy entries.
   */
  private Map<String, HumanEntityPolicyEntryDto> humanPolicies = new HashMap<>();
}

