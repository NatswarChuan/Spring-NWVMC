package io.github.natswarchuan.subresource.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.core.helper.DynamicQueryParameterParserHelper;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.exception.SubResourceNotFoundException;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleItem {
  private String id;
  private String itemName;
  private double unitPrice;
  private String status;
  private Integer rating;
  @Builder.Default
  private List<SampleComment> comments = new ArrayList<>();
}
