package io.github.natswarchuan.common.dto;

import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Standard RFC 6902 JSON Patch operation descriptor.
 *
 * <p>Supports atomic modification operations (replace, test, copy, move, remove, add)
 * on individual entity attributes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "RFC 6902 JSON Patch operation item")
public class JsonPatchOperationDto {

  @NotBlank
  @Schema(description = "Patch operation type (replace, test, copy, move, remove, add)", example = "replace")
  private String op;

  @NotBlank
  @Schema(description = "JSON Pointer path targeting entity attribute (e.g. /customerName, /price)", example = "/customerName")
  private String path;

  @Schema(description = "Target value to assign or assert against", example = "Alice Cooper")
  private Object value;

  @Schema(description = "Source path for copy and move operations", example = "/oldName")
  private String from;
}

