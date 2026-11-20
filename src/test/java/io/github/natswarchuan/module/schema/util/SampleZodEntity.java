package io.github.natswarchuan.module.schema.util;

import io.github.natswarchuan.module.schema.constant.ZodAndClientTestConstant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Top-level test fixture entity exercising Zod validation modifiers and typed Fetch client paths.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Setter
@NoArgsConstructor
public class SampleZodEntity {

  private UUID id;

  @NotBlank
  @Size(
      min = ZodAndClientTestConstant.CODE_MIN_LENGTH,
      max = ZodAndClientTestConstant.CODE_MAX_LENGTH)
  private String code;

  @NotBlank @Email private String email;

  @NotNull
  @Positive
  @Min(ZodAndClientTestConstant.PRIORITY_MIN)
  @Max(ZodAndClientTestConstant.PRIORITY_MAX)
  private Integer priority;

  @PositiveOrZero private BigDecimal amount;

  private LocalDate dueDate;

  private Instant createdAt;

  private boolean active;

  private List<String> tags;
}
