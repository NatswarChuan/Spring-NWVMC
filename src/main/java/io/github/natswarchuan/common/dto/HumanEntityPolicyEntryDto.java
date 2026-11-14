package io.github.natswarchuan.common.dto;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object mapping configuration properties for human policies from application.yml.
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
public class HumanEntityPolicyEntryDto implements Serializable {

  private static final long serialVersionUID = 1L;

  @Builder.Default
  private String lifecycle = CommonConstant.EMPTY_STRING;

  @Builder.Default
  private String security = CommonConstant.EMPTY_STRING;

  @Builder.Default
  private String masking = CommonConstant.EMPTY_STRING;

  @Builder.Default
  private String stateField = CommonConstant.EMPTY_STRING;
}

