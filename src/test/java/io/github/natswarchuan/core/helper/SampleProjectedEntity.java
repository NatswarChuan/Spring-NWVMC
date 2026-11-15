package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import java.util.Collections;
import java.util.List;
import java.util.Set;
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
public class SampleProjectedEntity {
  public String id;
  public String title;
  public String description;
  public String internalNotes;
}
