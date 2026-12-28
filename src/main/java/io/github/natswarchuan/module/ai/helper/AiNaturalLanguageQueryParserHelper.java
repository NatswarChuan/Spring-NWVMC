package io.github.natswarchuan.module.ai.helper;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.dto.AiQueryExecutionResultDto;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.config.properties.AiEngineProperties;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.ai.util.AiQueryResponseUtil;
import io.github.natswarchuan.module.ai.util.AiRegexPatternCacheUtil;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.helper.RowLevelSecurityFilterHelper;
import io.github.natswarchuan.module.security.helper.TenantSecurityFilterHelper;
import io.github.natswarchuan.module.security.util.FieldSecurityQueryGuardUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper translating human natural language requests into structured dynamic criteria filters
 * and executing corresponding persistence queries for Spring AI conversational assistants.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
public final class AiNaturalLanguageQueryParserHelper {

  private final DynamicEntityCrudService crudService;
  private final EntityMetadataIntrospectorHelper metadataHelper;
  private final ControllerToApiProperties frameworkProperties;
  private final TenantSecurityFilterHelper tenantSecurityFilterHelper;
  private final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;
  private final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper;

  /** Backward-compatible constructor for tests without security filter helpers. */
  public AiNaturalLanguageQueryParserHelper(
      final DynamicEntityCrudService crudService, final EntityMetadataIntrospectorHelper metadataHelper,
      final ControllerToApiProperties frameworkProperties) {
    this(crudService, metadataHelper, frameworkProperties, null, null, null, null);
  }
  /** Backward-compatible constructor wiring tenant and RLS filters without field guard. */
  public AiNaturalLanguageQueryParserHelper(
      final DynamicEntityCrudService crudService, final EntityMetadataIntrospectorHelper metadataHelper,
      final ControllerToApiProperties frameworkProperties, final TenantSecurityFilterHelper tenantSecurityFilterHelper,
      final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper) {
    this(crudService, metadataHelper, frameworkProperties, tenantSecurityFilterHelper, rowLevelSecurityFilterHelper, null, null);
  }
  /** Backward-compatible constructor enforcing tenant, RLS, and {@code @FieldSecurity}. */
  public AiNaturalLanguageQueryParserHelper(
      final DynamicEntityCrudService crudService, final EntityMetadataIntrospectorHelper metadataHelper,
      final ControllerToApiProperties frameworkProperties, final TenantSecurityFilterHelper tenantSecurityFilterHelper,
      final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper, final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this(crudService, metadataHelper, frameworkProperties, tenantSecurityFilterHelper, rowLevelSecurityFilterHelper, fieldSecurityMaskingHelper, null);
  }

  /** Primary DI constructor enforcing RBAC, tenant, RLS, masking, and AI feature flags. */
  public AiNaturalLanguageQueryParserHelper(
      final DynamicEntityCrudService crudService,
      final EntityMetadataIntrospectorHelper metadataHelper,
      final ControllerToApiProperties frameworkProperties,
      final TenantSecurityFilterHelper tenantSecurityFilterHelper,
      final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper,
      final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper) {
    this.crudService = crudService;
    this.metadataHelper = metadataHelper;
    this.frameworkProperties = frameworkProperties;
    this.tenantSecurityFilterHelper = tenantSecurityFilterHelper;
    this.rowLevelSecurityFilterHelper = rowLevelSecurityFilterHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
    this.entitySecurityEvaluatorHelper = entitySecurityEvaluatorHelper;
  }

  /**
   * Translates free-form natural language query prompt into dynamic criteria filters and executes query.
   *
   * @param <T> entity type
   * @param entityClass target entity class
   * @param requestDto natural language request parameters
   * @return structured execution result containing interpreted query and matching data
   */
  public <T> AiQueryExecutionResultDto<T> executeNaturalLanguageQuery(
      final Class<T> entityClass,
      final AiQueryRequestDto requestDto) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, AiConstant.OP_AI_NL_QUERY, entityClass.getSimpleName());
    assertNaturalLanguageQueryEnabled();
    if (Objects.nonNull(entitySecurityEvaluatorHelper)) {
      entitySecurityEvaluatorHelper.evaluateSecurity(entityClass, AiConstant.METHOD_AI_QUERY);
    }

    final DynamicQueryRequestDto queryDto = translatePromptToDynamicQuery(entityClass, requestDto);
    final DynamicQueryRequestDto securedQuery = applySecurityFilters(entityClass, queryDto);
    final PageResponse<T> rawPage = crudService.findPage(entityClass, securedQuery);
    final PageResponse<T> pageResponse = detachAndMaskPage(rawPage);

    final String interpretation = generateExplanation(entityClass, securedQuery);
    log.info(LogConstant.FINISH_METHOD, AiConstant.OP_AI_NL_QUERY);

    return AiQueryExecutionResultDto.<T>builder()
        .interpretedQuery(interpretation)
        .appliedFilters(securedQuery.getFilters())
        .pageData(pageResponse)
        .build();
  }

  /** Fails closed when AI engine or natural-language querying is disabled in properties. */
  public void assertNaturalLanguageQueryEnabled() {
    if (Objects.isNull(frameworkProperties)) {
      return;
    }
    final AiEngineProperties aiProps = frameworkProperties.getAi();
    if (Objects.isNull(aiProps)) {
      return;
    }
    if (!aiProps.isEnabled()) {
      throw new AccessDeniedBusinessException(
          AiConstant.OP_AI_NL_QUERY, AiConstant.MSG_AI_DISABLED);
    }
    if (!aiProps.isNaturalLanguageQueryEnabled()) {
      throw new AccessDeniedBusinessException(
          AiConstant.OP_AI_NL_QUERY, AiConstant.MSG_NL_QUERY_DISABLED);
    }
  }

  /** Detaches and applies caller-scoped {@code @FieldSecurity} masking to AI query results. */
  public <T> PageResponse<T> detachAndMaskPage(final PageResponse<T> rawPage) {
    return AiQueryResponseUtil.detachAndMaskPage(rawPage, fieldSecurityMaskingHelper);
  }

  /** Applies active multi-tenant and Row-Level Security filters to AI query criteria. */
  public DynamicQueryRequestDto applySecurityFilters(
      final Class<?> entityClass, final DynamicQueryRequestDto queryDto) {
    DynamicQueryRequestDto secured = queryDto;
    if (Objects.nonNull(tenantSecurityFilterHelper)) {
      secured = tenantSecurityFilterHelper.applyTenantSecurity(entityClass, secured);
    }
    if (Objects.nonNull(rowLevelSecurityFilterHelper)) {
      secured = rowLevelSecurityFilterHelper.applyRowLevelSecurity(entityClass, secured);
    }
    return secured;
  }

  /**
   * Inspects prompt text and entity metadata to construct a {@link DynamicQueryRequestDto}.
   *
   * @param entityClass target entity type
   * @param requestDto user request DTO
   * @return populated dynamic query request
   */
  public DynamicQueryRequestDto translatePromptToDynamicQuery(
      final Class<?> entityClass,
      final AiQueryRequestDto requestDto) {
    AiRegexPatternCacheUtil.validatePromptLength(requestDto.getPrompt());
    final List<FilterCriteriaDto> filters = new ArrayList<>();
    final EntityMetadataDto metadata = metadataHelper.extractEntityMetadata(entityClass);

    final String prompt = normalizePrompt(requestDto.getPrompt());

    if (Objects.nonNull(metadata.getBasicFields())) {
      for (final String field : metadata.getBasicFields()) {
        if (FieldSecurityQueryGuardUtil.canQueryAiField(
            this.fieldSecurityMaskingHelper, entityClass, field)) {
          detectAndApplyFiltersForField(prompt, field, filters);
        }
      }
    }

    final String sortField = resolveSortField(requestDto.getSort());
    assertSortFieldAllowed(entityClass, metadata, sortField);
    FieldSecurityQueryGuardUtil.assertFieldPathReadable(
        this.fieldSecurityMaskingHelper, entityClass, sortField);
    final String sortDirection = resolveSortDirection(requestDto.getDir());

    return DynamicQueryRequestDto.builder()
        .page(AiRegexPatternCacheUtil.normalizePageNumber(requestDto.getPage()))
        .size(AiRegexPatternCacheUtil.normalizePageSize(requestDto.getSize(), frameworkProperties))
        .sortField(sortField)
        .sortDirection(sortDirection)
        .filters(filters)
        .build();
  }

  /**
   * Detects relational operators and values associated with a field inside the prompt.
   *
   * @param prompt normalized lowercase prompt
   * @param field attribute name
   * @param filters target list collecting criteria
   */
  public void detectAndApplyFiltersForField(
      final String prompt,
      final String field,
      final List<FilterCriteriaDto> filters) {
    final String lowerField = field.toLowerCase(Locale.ROOT);
    if (!AiRegexPatternCacheUtil.containsWholeFieldToken(prompt, lowerField)) {
      return;
    }
    AiRegexPatternCacheUtil.detectFieldOperators(
        io.github.natswarchuan.module.ai.dto.AiOperatorDetectionContextDto.builder()
            .prompt(prompt)
            .lowerField(lowerField)
            .field(field)
            .filters(filters)
            .build());
  }

  /** Rejects sort fields outside entity metadata basic fields and primary key. */
  public void assertSortFieldAllowed(
      final Class<?> entityClass, final EntityMetadataDto metadata, final String sortField) {
    if (Objects.equals(sortField, CommonConstant.FIELD_ID)) {
      return;
    }
    if (containsBasicField(metadata, sortField)) {
      return;
    }
    throw new io.github.natswarchuan.exception.InvalidParameterException(
        entityClass.getSimpleName(), sortField);
  }

  /** Returns {@code true} when metadata lists {@code sortField} as a basic field. */
  public boolean containsBasicField(final EntityMetadataDto metadata, final String sortField) {
    if (Objects.isNull(metadata.getBasicFields())) {
      return false;
    }
    return metadata.getBasicFields().contains(sortField);
  }

  /**
   * Resolves safe sort field name.
   *
   * @param sortField requested sort field
   * @return valid field name
   */
  public String resolveSortField(final String sortField) {
    if (Objects.isNull(sortField)) {
      return CommonConstant.FIELD_ID;
    }
    if (sortField.isBlank()) {
      return CommonConstant.FIELD_ID;
    }
    return sortField;
  }

  /**
   * Resolves safe sort direction string.
   *
   * @param dir requested sort direction
   * @return "asc" or "desc"
   */
  public String resolveSortDirection(final String dir) {
    if (Objects.isNull(dir)) {
      return CommonConstant.SORT_ASC;
    }
    if (dir.equalsIgnoreCase(CommonConstant.SORT_DESC)) {
      return CommonConstant.SORT_DESC;
    }
    return CommonConstant.SORT_ASC;
  }

  /**
   * Normalizes prompt string to lowercase with consolidated whitespace.
   *
   * @param rawPrompt incoming prompt string
   * @return clean lowercase string
   */
  public String normalizePrompt(final String rawPrompt) {
    if (Objects.isNull(rawPrompt)) {
      return CommonConstant.EMPTY_STRING;
    }
    return rawPrompt.toLowerCase(Locale.ROOT).trim();
  }

  /** Builds human-readable narrative explaining interpreted query filters. */
  public String generateExplanation(final Class<?> entityClass, final DynamicQueryRequestDto queryDto) {
    return AiQueryResponseUtil.generateExplanation(entityClass, queryDto);
  }
}
