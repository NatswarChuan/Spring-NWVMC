package io.github.natswarchuan.module.ai.helper;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Spring AI contextual documentation and tool-schema provider filtering {@code @FieldSecurity}
 * restricted attributes before emitting LLM prompts or tool definitions.
 *
 * @author NatswarChuan
 * @version 0.1.4
 */
@Slf4j
@AutoComponent
public final class DynamicEntityAiMetadataProviderHelper {

  private final EntityMetadataIntrospectorHelper introspectorHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Backward-compatible constructor for tests without field-security masking. */
  public DynamicEntityAiMetadataProviderHelper(
      final EntityMetadataIntrospectorHelper introspectorHelper) {
    this(introspectorHelper, null);
  }

  /** Primary DI constructor stripping restricted fields from AI context and tool schemas. */
  public DynamicEntityAiMetadataProviderHelper(
      final EntityMetadataIntrospectorHelper introspectorHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.introspectorHelper = introspectorHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /** Generates a caller-scoped system context prompt for Spring AI ChatClient. */
  public String generateSystemContextPrompt(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    log.info(LogConstant.START_METHOD_WITH_PARAM, AiConstant.OP_AI_CONTEXT, entityClass.getSimpleName());
    final EntityMetadataDto metadata = generateAiToolSchema(entityClass);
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

  /** Extracts caller-scoped tool specification metadata for Spring AI tool calling. */
  public EntityMetadataDto generateAiToolSchema(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return null;
    }
    log.info(LogConstant.START_METHOD_WITH_PARAM, AiConstant.OP_AI_TOOL_SCHEMA, entityClass.getSimpleName());
    final EntityMetadataDto metadata = introspectorHelper.extractEntityMetadata(entityClass);
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      log.info(LogConstant.FINISH_METHOD, AiConstant.OP_AI_TOOL_SCHEMA);
      return metadata;
    }
    final EntityMetadataDto filtered =
        metadata.toBuilder()
            .basicFields(filterVisible(entityClass, metadata.getBasicFields()))
            .singularEagerRelations(filterVisible(entityClass, metadata.getSingularEagerRelations()))
            .collectionEagerRelations(
                filterVisible(entityClass, metadata.getCollectionEagerRelations()))
            .build();
    log.info(LogConstant.FINISH_METHOD, AiConstant.OP_AI_TOOL_SCHEMA);
    return filtered;
  }

  /** Filters attribute names against caller {@code @FieldSecurity} visibility. */
  public List<String> filterVisible(final Class<?> entityClass, final List<String> fields) {
    if (Objects.isNull(fields)) {
      return List.of();
    }
    final List<String> visible = new ArrayList<>(fields.size());
    for (final String field : fields) {
      if (fieldSecurityMaskingHelper.canCallerViewField(entityClass, field)) {
        visible.add(field);
      }
    }
    return visible;
  }
}
