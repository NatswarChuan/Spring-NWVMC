package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SampleAuditableEntity {
  private String title;
  private String status;
  private Double price;
}
