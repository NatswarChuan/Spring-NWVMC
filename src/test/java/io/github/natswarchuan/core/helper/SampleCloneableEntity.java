package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleCloneableEntity {
  public String id;
  public String title;
  public Integer counter;
  public Boolean active;
}
