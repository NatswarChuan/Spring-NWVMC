package io.github.natswarchuan.common.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * object bieu dien details error check valid of fromng field input data.
 * @author NatswarChuan
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class ValidationErrorDetail {

  private String field;
  private String rejectedValue;
  private String message;
}

