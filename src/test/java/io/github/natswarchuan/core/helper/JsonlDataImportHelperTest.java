package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.core.proxy.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.service.batch.ChunkedBatchProcessingService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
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
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link JsonlDataImportHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@ExtendWith(MockitoExtension.class)
class JsonlDataImportHelperTest {

  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class SampleJsonlProduct {
    private String productCode;
    private String name;
    private BigDecimal price;
  }

  @Mock
  private ProxyInvocationDependenciesHelper deps;

  @Mock
  private ChunkedBatchProcessingService batchProcessingService;

  private JsonlDataImportHelper helper;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    objectMapper = new ObjectMapper();
    helper = new JsonlDataImportHelper(objectMapper);
  }

  @Test
  @DisplayName("importJsonl should return empty result when content is null or empty")
  void importJsonl_ReturnsEmptyResult_WhenContentIsNullOrEmpty() {
    final BatchExecutionResultDto nullResult = helper.importJsonl(SampleJsonlProduct.class, null, deps);
    assertThat(nullResult.getTotalSubmitted()).isZero();
    assertThat(nullResult.getSuccessCount()).isZero();

    final BatchExecutionResultDto emptyResult = helper.importJsonl(SampleJsonlProduct.class, "   ", deps);
    assertThat(emptyResult.getTotalSubmitted()).isZero();
    assertThat(emptyResult.getSuccessCount()).isZero();
  }

  @Test
  @DisplayName("importJsonl should parse valid JSONL lines and delegate to batch persistence")
  void importJsonl_ParsesValidLinesAndPersists_Successfully() {
    final String jsonl = "{\"productCode\":\"P-100\",\"name\":\"Keyboard\",\"price\":49.99}\n"
        + "{\"productCode\":\"P-101\",\"name\":\"Mouse\",\"price\":29.99}";

    when(deps.getBatchProcessingService()).thenReturn(batchProcessingService);
    when(batchProcessingService.executeChunkedBatch(eq(SampleJsonlProduct.class), any(), anyInt()))
        .thenReturn(BatchExecutionResultDto.builder()
            .totalSubmitted(2)
            .totalProcessed(2)
            .successCount(2)
            .failureCount(0)
            .errors(List.of())
            .build());

    final BatchExecutionResultDto result = helper.importJsonl(SampleJsonlProduct.class, jsonl, deps);

    assertThat(result.getTotalSubmitted()).isEqualTo(2);
    assertThat(result.getSuccessCount()).isEqualTo(2);
    assertThat(result.getFailureCount()).isZero();
    assertThat(result.getErrors()).isEmpty();
  }

  @Test
  @DisplayName("importJsonl should ignore blank lines and comment lines starting with hash")
  void importJsonl_IgnoresBlankAndCommentLines_Successfully() {
    final String jsonl = "# Product Catalog Dump\n\n"
        + "{\"productCode\":\"P-200\",\"name\":\"Monitor\",\"price\":199.99}\n"
        + "   \n"
        + "# End of file";

    when(deps.getBatchProcessingService()).thenReturn(batchProcessingService);
    when(batchProcessingService.executeChunkedBatch(eq(SampleJsonlProduct.class), any(), anyInt()))
        .thenReturn(BatchExecutionResultDto.builder()
            .totalSubmitted(1)
            .totalProcessed(1)
            .successCount(1)
            .failureCount(0)
            .errors(List.of())
            .build());

    final BatchExecutionResultDto result = helper.importJsonl(SampleJsonlProduct.class, jsonl, deps);

    assertThat(result.getTotalSubmitted()).isEqualTo(1);
    assertThat(result.getSuccessCount()).isEqualTo(1);
  }

  @Test
  @DisplayName("importJsonl should capture invalid JSON line errors with rowIndex and errorMessage")
  void importJsonl_CapturesInvalidJsonErrors_Accurately() {
    final String jsonl = "{\"productCode\":\"P-300\",\"name\":\"Valid Item\",\"price\":10.00}\n"
        + "{malformed_json_without_quotes}\n"
        + "{\"productCode\":\"P-302\",\"name\":\"Another Item\",\"price\":20.00}";

    when(deps.getBatchProcessingService()).thenReturn(batchProcessingService);
    when(batchProcessingService.executeChunkedBatch(eq(SampleJsonlProduct.class), any(), anyInt()))
        .thenReturn(BatchExecutionResultDto.builder()
            .totalSubmitted(2)
            .totalProcessed(2)
            .successCount(2)
            .failureCount(0)
            .errors(List.of())
            .build());

    final BatchExecutionResultDto result = helper.importJsonl(SampleJsonlProduct.class, jsonl, deps);

    assertThat(result.getTotalSubmitted()).isEqualTo(3);
    assertThat(result.getSuccessCount()).isEqualTo(2);
    assertThat(result.getFailureCount()).isEqualTo(1);
    assertThat(result.getErrors()).hasSize(1);

    final BatchRowErrorDto error = result.getErrors().get(0);
    assertThat(error.getRowIndex()).isEqualTo(2);
    assertThat(error.getErrorMessage()).isNotBlank();
  }

  @Test
  @DisplayName("importJsonl should return failure summary when all lines are invalid JSON")
  void importJsonl_ReturnsFailureSummary_WhenAllLinesAreMalformed() {
    final String jsonl = "not_json_1\nnot_json_2";

    final BatchExecutionResultDto result = helper.importJsonl(SampleJsonlProduct.class, jsonl, deps);

    assertThat(result.getTotalSubmitted()).isEqualTo(2);
    assertThat(result.getSuccessCount()).isZero();
    assertThat(result.getFailureCount()).isEqualTo(2);
    assertThat(result.getErrors()).hasSize(2);
  }
}
