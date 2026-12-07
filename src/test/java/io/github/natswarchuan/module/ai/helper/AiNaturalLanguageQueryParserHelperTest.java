package io.github.natswarchuan.module.ai.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.dto.AiQueryExecutionResultDto;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link AiNaturalLanguageQueryParserHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public class AiNaturalLanguageQueryParserHelperTest {

  private DynamicEntityCrudService crudService;
  private EntityMetadataIntrospectorHelper metadataHelper;
  private AiNaturalLanguageQueryParserHelper parserHelper;


  @BeforeEach
  public void setUp() {
    crudService = mock(DynamicEntityCrudService.class);
    metadataHelper = mock(EntityMetadataIntrospectorHelper.class);
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    parserHelper = new AiNaturalLanguageQueryParserHelper(crudService, metadataHelper, properties);

    final EntityMetadataDto metadata = EntityMetadataDto.builder()
        .entityName("SamplePostEntity")
        .basicFields(List.of("id", "title", "viewCount", "status"))
        .build();
    when(metadataHelper.extractEntityMetadata(SamplePostEntity.class)).thenReturn(metadata);
  }

  @Test
  @DisplayName("translatePromptToDynamicQuery: Parses greater than and equality expressions into filter criteria")
  public void translatePromptToDynamicQuery_ComplexPrompt_GeneratesAccurateFilters() {
    final AiQueryRequestDto request = AiQueryRequestDto.builder()
        .prompt("Find records where viewCount greater than 500 and status equals ACTIVE")
        .page(0)
        .size(10)
        .build();

    final DynamicQueryRequestDto queryDto = parserHelper.translatePromptToDynamicQuery(SamplePostEntity.class, request);

    assertThat(queryDto.getFilters()).hasSize(2);
    assertThat(queryDto.getFilters()).anyMatch(f ->
        f.getFieldPath().equals("viewCount") && f.getOperator().equals("gt") && f.getRawValue().equals("500")
    );
    assertThat(queryDto.getFilters()).anyMatch(f ->
        f.getFieldPath().equals("status") && f.getOperator().equals("eq") && f.getRawValue().equalsIgnoreCase("ACTIVE")
    );
  }

  @Test
  @DisplayName("executeNaturalLanguageQuery: Executes query against service and returns structured result")
  public void executeNaturalLanguageQuery_ValidPrompt_ReturnsExecutionResult() {
    final AiQueryRequestDto request = AiQueryRequestDto.builder()
        .prompt("title containing Spring")
        .build();

    final PageResponse<SamplePostEntity> mockResponse = PageResponse.<SamplePostEntity>builder()
        .content(List.of(new SamplePostEntity()))
        .totalElements(1L)
        .build();

    when(crudService.findPage(eq(SamplePostEntity.class), any())).thenReturn(mockResponse);

    final AiQueryExecutionResultDto<SamplePostEntity> result =
        parserHelper.executeNaturalLanguageQuery(SamplePostEntity.class, request);

    assertThat(result).isNotNull();
    assertThat(result.getInterpretedQuery()).contains("SamplePostEntity");
    assertThat(result.getPageData().getTotalElements()).isEqualTo(1L);
  }

  @Test
  @DisplayName("translatePromptToDynamicQuery rejects oversized prompt and clamps page size bounds")
  public void translatePromptToDynamicQuery_OversizedPromptAndSize_EnforcesGuardrails() {
    final AiQueryRequestDto hugeSizeReq =
        AiQueryRequestDto.builder().prompt("status equals ACTIVE").page(-3).size(50_000).build();
    final DynamicQueryRequestDto clamped =
        parserHelper.translatePromptToDynamicQuery(SamplePostEntity.class, hugeSizeReq);
    assertThat(clamped.getPage()).isZero();
    assertThat(clamped.getSize()).isLessThanOrEqualTo(200);

    final String oversizedPrompt = "a".repeat(1001);
    final AiQueryRequestDto invalidReq =
        AiQueryRequestDto.builder().prompt(oversizedPrompt).build();
    assertThatThrownBy(
            () -> parserHelper.translatePromptToDynamicQuery(SamplePostEntity.class, invalidReq))
        .isInstanceOf(InvalidParameterException.class);
  }
}

