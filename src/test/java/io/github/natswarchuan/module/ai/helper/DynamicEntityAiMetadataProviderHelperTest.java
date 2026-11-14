package io.github.natswarchuan.module.ai.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * test unit for {@link DynamicEntityAiMetadataProviderHelper} supports integration Spring AI.
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class DynamicEntityAiMetadataProviderHelperTest {

  private DynamicEntityAiMetadataProviderHelper aiMetadataProviderHelper;

  @Mock
  private EntityMetadataIntrospectorHelper introspectorHelper;

  @BeforeEach
  public void setUp() {
    aiMetadataProviderHelper = new DynamicEntityAiMetadataProviderHelper(introspectorHelper);
  }

  static class SampleAiEntity {}

  @Test
  @DisplayName("generateSystemchildtextPrompt: returns string rong when entityClass la null")
  public void generateSystemContextPrompt_NullClass_ReturnsEmptyString() {
    final String prompt = aiMetadataProviderHelper.generateSystemContextPrompt(null);
    assertThat(prompt).isEqualTo(CommonConstant.EMPTY_STRING);
  }

  @Test
  @DisplayName("generateSystemchildtextPrompt: generates Prompt context Spring AI fully tag and field data")
  public void generateSystemContextPrompt_ValidEntity_ProducesContextPrompt() {
    final EntityMetadataDto metadata = EntityMetadataDto.builder()
        .entityName("SampleAiEntity")
        .endpointBasePath("/api/v1/sample-ai-entities")
        .idFieldName("id")
        .basicFields(List.of("name", "status"))
        .singularEagerRelations(List.of("category"))
        .supportedOperators(List.of("eq", "like", "gt"))
        .build();

    given(introspectorHelper.extractEntityMetadata(SampleAiEntity.class)).willReturn(metadata);

    final String prompt = aiMetadataProviderHelper.generateSystemContextPrompt(SampleAiEntity.class);

    assertThat(prompt).contains(AiConstant.LABEL_ENTITY + "SampleAiEntity");
    assertThat(prompt).contains(AiConstant.LABEL_ENDPOINT + "/api/v1/sample-ai-entities");
    assertThat(prompt).contains(AiConstant.LABEL_ID_FIELD + "id");
    assertThat(prompt).contains(AiConstant.LABEL_BASIC_FIELDS);
    assertThat(prompt).contains("name,status");
    assertThat(prompt).contains(AiConstant.LABEL_EAGER_RELATIONS);
    assertThat(prompt).contains(AiConstant.LABEL_SUPPORTED_OPERATORS);
  }

  @Test
  @DisplayName("generateAiToolSchema: returns EntityMetadataDto luoc do goi cong cu (Tool Calling)")
  public void generateAiToolSchema_ValidEntity_ReturnsMetadata() {
    final EntityMetadataDto metadata = EntityMetadataDto.builder()
        .entityName("SampleAiEntity")
        .endpointBasePath("/api/v1/sample-ai-entities")
        .idFieldName("id")
        .basicFields(List.of("name"))
        .build();

    given(introspectorHelper.extractEntityMetadata(SampleAiEntity.class)).willReturn(metadata);

    final EntityMetadataDto schema = aiMetadataProviderHelper.generateAiToolSchema(SampleAiEntity.class);

    assertThat(schema).isNotNull();
    assertThat(schema.getEntityName()).isEqualTo("SampleAiEntity");
  }

  @Test
  @DisplayName("generateAiToolSchema: returns null when entityClass la null")
  public void generateAiToolSchema_NullClass_ReturnsNull() {
    assertThat(aiMetadataProviderHelper.generateAiToolSchema(null)).isNull();
  }
}

