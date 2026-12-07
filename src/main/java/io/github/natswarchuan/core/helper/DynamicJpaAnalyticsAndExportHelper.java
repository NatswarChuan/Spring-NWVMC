package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.common.util.CriteriaTupleMappingUtil;
import io.github.natswarchuan.common.util.CsvExportFormattingUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.util.AnalyticsExportSecurityUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Helper executing multi-dimensional aggregation analytics, distinct queries, Top-N ranking, and CSV exports.
 *
 * <p>Handles {@code GET /group-by}, {@code GET /distinct}, {@code GET /top},
 * and RFC-4180 compliant {@code GET /export/csv} endpoints.
 *
 * @author NatswarChuan
 */
@AutoComponent
public final class DynamicJpaAnalyticsAndExportHelper {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Backward-compatible constructor without field-security masking enforcement. */
  public DynamicJpaAnalyticsAndExportHelper(
      final EntityManager entityManager,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper,
      final EntityBusinessRuleEngineHelper businessRuleEngineHelper) {
    this(
        entityManager,
        jpaExecutionHelper,
        predicateBuilderHelper,
        businessRuleEngineHelper,
        null);
  }

  /** Primary DI constructor enforcing field security across analytics, distinct, and CSV export. */
  public DynamicJpaAnalyticsAndExportHelper(
      final EntityManager entityManager,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper,
      final EntityBusinessRuleEngineHelper businessRuleEngineHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.entityManager = entityManager;
    this.jpaExecutionHelper = jpaExecutionHelper;
    this.predicateBuilderHelper = predicateBuilderHelper;
    this.businessRuleEngineHelper = businessRuleEngineHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /** Queries distinct non-null values of an authorized attribute or association path. */
  public <E> List<String> executeDistinctValuesQuery(
      final Class<E> entityClass,
      final String fieldPath,
      final DynamicQueryRequestDto queryRequest) {
    if (!businessRuleEngineHelper.isNotBlankString(fieldPath)) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_FIELD, CommonConstant.EMPTY_STRING);
    }
    AnalyticsExportSecurityUtil.assertCallerCanViewField(
        entityClass, fieldPath.trim(), fieldSecurityMaskingHelper);
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<Tuple> cq = cb.createTupleQuery();
    final Root<E> root = cq.from(entityClass);
    final List<Predicate> predicates = predicateBuilderHelper.buildAllPredicates(
        cb,
        root,
        queryRequest
    );
    final Path<?> targetPath = predicateBuilderHelper.resolveAttributePath(root, fieldPath.trim());
    predicates.add(cb.isNotNull(targetPath));

    cq.multiselect(targetPath)
        .distinct(true)
        .where(predicates.toArray(new Predicate[CommonConstant.ZERO]))
        .orderBy(cb.asc(targetPath));

    final List<Tuple> tuples =
        entityManager
            .createQuery(cq)
            .setMaxResults(predicateBuilderHelper.resolveMaxUnpagedFetchLimit())
            .getResultList();
    final List<String> distinctValues = new ArrayList<>();
    for (final Tuple tuple : tuples) {
      distinctValues.add(Objects.toString(tuple.get(CommonConstant.ZERO), CommonConstant.EMPTY_STRING));
    }
    return distinctValues;
  }

  /**
   * Queries Top-N entity records ordered descending by a specified attribute combined with dynamic filters.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param fieldPath the metric field to sort descending
   * @param queryRequest the query request containing filter conditions and limit
   * @return the list of Top-N entities
   * @throws InvalidParameterException if the field path is blank
   */
  public <E> List<E> executeTopRecordsQuery(
      final Class<E> entityClass,
      final String fieldPath,
      final DynamicQueryRequestDto queryRequest) {
    if (!businessRuleEngineHelper.isNotBlankString(fieldPath)) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_FIELD, CommonConstant.EMPTY_STRING);
    }
    final DynamicQueryRequestDto topQuery = queryRequest.toBuilder()
        .page(CommonConstant.ZERO)
        .sortField(fieldPath.trim())
        .sortDirection(CommonConstant.SORT_DESC)
        .build();
    return jpaExecutionHelper.fetchMatchingRecords(entityClass, topQuery, true);
  }

  /**
   * Executes multi-dimensional group-by analytics computing count, sum, average, min, and max aggregations.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param queryRequest the dynamic query filter request
   * @param queryParams the parameter map containing {@code groupField} and {@code valueField}
   * @return the list of {@link GroupByAnalyticsDto} aggregation metrics
   * @throws InvalidParameterException if grouping or value fields are missing
   */
  public <E> List<GroupByAnalyticsDto> executeGroupByAnalytics(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest,
      final Map<String, String> queryParams) {
    if (Objects.isNull(queryParams)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_GROUP_FIELD, CommonConstant.EMPTY_STRING);
    }
    final String groupField = AnalyticsExportSecurityUtil.resolveParamAlias(
        queryParams, ApiEndpointConstant.PARAM_GROUP_FIELD, ApiEndpointConstant.PARAM_GROUP_BY);
    final String valueField = AnalyticsExportSecurityUtil.resolveParamAlias(
        queryParams, ApiEndpointConstant.PARAM_VALUE_FIELD, ApiEndpointConstant.PARAM_FIELD);
    if (!businessRuleEngineHelper.isNotBlankString(groupField)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_GROUP_FIELD, CommonConstant.EMPTY_STRING);
    }
    if (!businessRuleEngineHelper.isNotBlankString(valueField)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_VALUE_FIELD, CommonConstant.EMPTY_STRING);
    }
    AnalyticsExportSecurityUtil.assertCallerCanViewField(
        entityClass, groupField, fieldSecurityMaskingHelper);
    AnalyticsExportSecurityUtil.assertCallerCanViewField(
        entityClass, valueField, fieldSecurityMaskingHelper);

    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<Tuple> cq = cb.createTupleQuery();
    final Root<E> root = cq.from(entityClass);
    final List<Predicate> predicates = predicateBuilderHelper.buildAllPredicates(
        cb,
        root,
        queryRequest
    );

    final Path<?> groupPath = predicateBuilderHelper.resolveAttributePath(root, groupField.trim());
    final Path<?> valuePath = predicateBuilderHelper.resolveAttributePath(root, valueField.trim());
    final Expression<BigDecimal> decimalExpr = valuePath.as(BigDecimal.class);
    final Expression<Double> doubleExpr = valuePath.as(Double.class);

    cq.multiselect(
        groupPath,
        cb.count(root),
        cb.sum(decimalExpr),
        cb.avg(doubleExpr),
        cb.min(decimalExpr),
        cb.max(decimalExpr)
    ).where(predicates.toArray(new Predicate[CommonConstant.ZERO]))
        .groupBy(groupPath);

    final List<Tuple> tuples =
        entityManager
            .createQuery(cq)
            .setMaxResults(predicateBuilderHelper.resolveMaxUnpagedFetchLimit())
            .getResultList();
    return mapTuplesToGroupByDtos(groupField.trim(), valueField.trim(), tuples);
  }

  /**
   * Maps criteria {@link Tuple} rows into {@link GroupByAnalyticsDto} objects.
   *
   * @param groupField the group-by field name
   * @param valueField the metric value field name
   * @param tuples the list of criteria result tuples
   * @return the list of {@link GroupByAnalyticsDto} instances
   */
  public List<GroupByAnalyticsDto> mapTuplesToGroupByDtos(
      final String groupField,
      final String valueField,
      final List<Tuple> tuples) {
    final List<GroupByAnalyticsDto> results = new ArrayList<>();
    for (final Tuple tuple : tuples) {
      final String groupKey = Objects.toString(
          tuple.get(CommonConstant.ZERO),
          CommonConstant.EMPTY_STRING
      );
      final Long countVal = tuple.get(CommonConstant.ONE, Long.class);
      final BigDecimal sumVal = tuple.get(CommonConstant.TWO, BigDecimal.class);
      final Double avgVal = tuple.get(CommonConstant.THREE, Double.class);
      final BigDecimal minVal = tuple.get(CommonConstant.FOUR, BigDecimal.class);
      final BigDecimal maxVal = tuple.get(CommonConstant.FIVE, BigDecimal.class);

      results.add(GroupByAnalyticsDto.builder()
          .groupField(groupField)
          .groupKey(groupKey)
          .valueField(valueField)
          .count(Objects.requireNonNullElse(countVal, CommonConstant.ZERO_LONG))
          .sum(Objects.requireNonNullElse(sumVal, BigDecimal.ZERO))
          .average(formatDoubleAverage(avgVal))
          .min(Objects.requireNonNullElse(minVal, BigDecimal.ZERO))
          .max(Objects.requireNonNullElse(maxVal, BigDecimal.ZERO))
          .build());
    }
    return results;
  }

  /**
   * Normalizes a {@link Double} average value into {@link BigDecimal} rounded to two decimal places.
   *
   * @param avgVal the raw double average value
   * @return the formatted {@link BigDecimal} value
   */
  public BigDecimal formatDoubleAverage(final Double avgVal) {
    return CriteriaTupleMappingUtil.convertDoubleToBigDecimal(avgVal);
  }

  /** Exports detached, field-masked entity records into an RFC-4180 CSV string. */
  public <E> String executeCsvExport(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    final List<E> rawRecords =
        jpaExecutionHelper.fetchMatchingRecords(entityClass, queryRequest, false);
    final List<E> records =
        AnalyticsExportSecurityUtil.detachAndMask(
            entityManager, fieldSecurityMaskingHelper, rawRecords);
    final List<Field> exportFields = CsvExportFormattingUtil.collectExportableFields(entityClass);
    final StringBuilder csvBuilder = new StringBuilder();

    CsvExportFormattingUtil.appendCsvHeaderRow(csvBuilder, exportFields);
    for (final E entityItem : records) {
      appendCsvDataRow(csvBuilder, exportFields, entityItem);
    }
    return csvBuilder.toString();
  }

  /**
   * Appends an individual entity data row to the CSV buffer.
   *
   * @param <E> the entity type
   * @param csvBuilder the CSV string buffer
   * @param fields the list of exported fields
   * @param entityItem the entity record
   */
  public <E> void appendCsvDataRow(
      final StringBuilder csvBuilder, final List<Field> fields, final E entityItem) {
    final UUID id = businessRuleEngineHelper.extractEntityId(entityItem);
    final List<String> cellValues = new ArrayList<>();
    for (final Field field : fields) {
      cellValues.add(businessRuleEngineHelper.readFieldAsString(field, entityItem));
    }
    CsvExportFormattingUtil.appendFormattedCsvRow(csvBuilder, String.valueOf(id), cellValues);
  }

  /**
   * Escapes and quotes special characters in a CSV cell value according to RFC-4180.
   *
   * @param rawValue the unescaped raw string value
   * @return the escaped and quoted CSV cell value
   */
  public String escapeCsvCell(final String rawValue) {
    return CsvExportFormattingUtil.escapeCsvCell(rawValue);
  }
}
