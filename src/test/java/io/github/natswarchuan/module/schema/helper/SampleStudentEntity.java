package io.github.natswarchuan.module.schema.helper;

import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sample entity used strictly for testing TypeScript and JSON Schema generation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleStudentEntity {

  @Id
  @NotNull
  private UUID id;

  @NotBlank
  private String studentName;

  @NotNull
  private Integer grade;

  private BigDecimal tuitionFee;

  private Boolean active;

  private Date enrollmentDate;

  private Instant lastLoginAt;

  private List<String> tags;
}

