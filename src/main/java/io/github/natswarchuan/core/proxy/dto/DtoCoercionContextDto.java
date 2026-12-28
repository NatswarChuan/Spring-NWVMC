package io.github.natswarchuan.core.proxy.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Parameter object encapsulating inbound DTO conversion and Bean Validation dependencies.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DtoCoercionContextDto {

  private Class<?> targetClass;
  private Validator validator;
  private ObjectMapper objectMapper;
}
