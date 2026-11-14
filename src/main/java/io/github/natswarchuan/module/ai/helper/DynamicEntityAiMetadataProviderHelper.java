package io.github.natswarchuan.module.ai.helper;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * The Spring AI ecosystem integration assistant provides contextual documentation and Tool Definition
 * automatically generated from the entity structure for {@code ChatClient} and {@code VectorStore}.
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicEntityAiMetadataProviderHelper {

  private final EntityMetadataIntrospectorHelper introspectorHelper;

  /**
   * Generate System Prompt Context for Spring AI ChatClient.
   *
   * @param entityClass target entity class
   * @return string describing the detailed entity structure for the large language model (LLM)
   */
  public String generateSystemContextPrompt(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    log.info(LogConstant.START_METHOD_WITH_PARAM, AiConstant.OP_AI_CONTEXT, entityClass.getSimpleName());
    final EntityMetadataDto metadata = introspectorHelper.extractEntityMetadata(entityClass);
    final StringBuilder builder = new StringBuilder();
    builder.append(AiConstant.LABEL_ENTITY).append(metadata.getEntityName()).append(AiConstant.NEWLINE);
    builder.append(AiConstant.LABEL_ENDPOINT).append(metadata.getEndpointBasePath()).append(AiConstant.NEWLINE);
    builder.append(AiConstant.LABEL_ID_FIELD).append(metadata.getIdFieldName()).append(AiConstant.NEWLINE);
    builder.append(AiConstant.LABEL_BASIC_FIELDS)
        .append(String.join(CommonConstant.COMMA_SEPARATOR, metadata.getBasicFields()))
        .append(AiConstant.NEWLINE);
    builder.append(AiConstant.LABEL_EAGER_RELATIONS)
        .append(String.join(CommonConstant.COMMA_SEPARATOR, metadata.getSingularEagerRelations()))
        .append(AiConstant.NEWLINE);
    builder.append(AiConstant.LABEL_SUPPORTED_OPERATORS)
        .append(String.join(CommonConstant.COMMA_SEPARATOR, metadata.getSupportedOperators()))
        .append(AiConstant.NEWLINE);
    log.info(LogConstant.FINISH_METHOD, AiConstant.OP_AI_CONTEXT);
    return builder.toString();
  }

  /**
   * Extract tool specification information for Spring AI's Tool Calling feature.
   *
   * @param entityClass entity class
   * @return object {@link EntityMetadataDto} represents the engine schema
   */
  public EntityMetadataDto generateAiToolSchema(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return null;
    }
    log.info(LogConstant.START_METHOD_WITH_PARAM, AiConstant.OP_AI_TOOL_SCHEMA, entityClass.getSimpleName());
    final EntityMetadataDto metadata = introspectorHelper.extractEntityMetadata(entityClass);
    log.info(LogConstant.FINISH_METHOD, AiConstant.OP_AI_TOOL_SCHEMA);
    return metadata;
  }
}
