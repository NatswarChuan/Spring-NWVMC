package io.github.natswarchuan.common.dto;

import java.io.Serializable;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating fully parsed declarative business policies
 * for an enterprise domain entity.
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
public class HumanPolicyDefinitionDto implements Serializable {

  private static final long serialVersionUID = 1L;

  private String entityName;

  private String stateFieldName;

  private String initialState;

  @Builder.Default
  private Map<String, Set<String>> allowedTransitions = Collections.emptyMap();

  @Builder.Default
  private Set<String> deletableStates = Collections.emptySet();

  @Builder.Default
  private Set<String> readRoles = Collections.emptySet();

  @Builder.Default
  private Set<String> writeRoles = Collections.emptySet();

  @Builder.Default
  private Set<String> deleteRoles = Collections.emptySet();

  @Builder.Default
  private Map<String, HumanFieldMaskPolicyDto> fieldMasks = Collections.emptyMap();
}

