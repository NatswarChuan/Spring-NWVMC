package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.exception.custom.InvalidParameterException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper executing multi-dimensional aggregation analytics, distinct queries, Top-N ranking, and CSV exports.
 *
 * <p>Handles {@code GET /group-by}, {@code GET /distinct}, {@code GET /top},
 * and RFC-4180 compliant {@code GET /export/csv} endpoints.
 *
 * @author NatswarChuan
 */
@AutoComponent
@RequiredArgsConstructor
public final class DynamicJpaAnalyticsAndExportHelper {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;

  /**
   * Queries distinct non-null values of an attribute or association path for dropdown filter navigation.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param fieldPath the attribute or relationship path to extract
   * @param queryRequest the dynamic query request
   * @return the sorted list of distinct string values
   * @throws InvalidParameterException if the field path is blank
   */
  public <E> List<String> executeDistinctValuesQuery(
      final Class<E> entityClass,
      final String fieldPath,
      final DynamicQueryRequestDto queryRequest) {
    if (!businessRuleEngineHelper.isNotBlankString(fieldPath)) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_FIELD, CommonConstant.EMPTY_STRING);
    }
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

    final List<Tuple> tuples = entityManager.createQuery(cq).getResultList();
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
          ApiEndpointConstant.PARAM_GROUP_FIELD,
          CommonConstant.EMPTY_STRING
      );
    }
    String groupField = queryParams.get(ApiEndpointConstant.PARAM_GROUP_FIELD);
    if (!businessRuleEngineHelper.isNotBlankString(groupField)) {
      groupField = queryParams.get(ApiEndpointConstant.PARAM_GROUP_BY);
    }
    String valueField = queryParams.get(ApiEndpointConstant.PARAM_VALUE_FIELD);
    if (!businessRuleEngineHelper.isNotBlankString(valueField)) {
      valueField = queryParams.get(ApiEndpointConstant.PARAM_FIELD);
    }
    if (!businessRuleEngineHelper.isNotBlankString(groupField)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_GROUP_FIELD,
          CommonConstant.EMPTY_STRING
      );
    }
    if (!businessRuleEngineHelper.isNotBlankString(valueField)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_VALUE_FIELD,
          CommonConstant.EMPTY_STRING
      );
    }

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

    final List<Tuple> tuples = entityManager.createQuery(cq).getResultList();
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
    if (Objects.isNull(avgVal)) {
      return BigDecimal.ZERO;
    }
    return BigDecimal.valueOf(avgVal).setScale(CommonConstant.TWO, RoundingMode.HALF_UP);
  }

  /**
   * Exports matching entity records into an RFC-4180 compliant CSV formatted string.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param queryRequest the dynamic query filter and sort request
   * @return the CSV file content string
   */
  public <E> String executeCsvExport(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest) {
    final List<E> records = jpaExecutionHelper.fetchMatchingRecords(
        entityClass,
        queryRequest,
        true
    );
    final List<Field> exportFields = collectExportableFields(entityClass);
    final StringBuilder csvBuilder = new StringBuilder();

    appendCsvHeaderRow(csvBuilder, exportFields);
    for (final E entityItem : records) {
      appendCsvDataRow(csvBuilder, exportFields, entityItem);
    }
    return csvBuilder.toString();
  }

  /**
   * Collects exportable scalar fields from the target entity class.
   *
   * @param entityClass the entity class
   * @return the list of exportable {@link Field} instances
   */
  public List<Field> collectExportableFields(final Class<?> entityClass) {
    final List<Field> fields = new ArrayList<>();
    for (final Field field : entityClass.getDeclaredFields()) {
      if (isExportableScalarField(field)) {
        fields.add(field);
      }
    }
    return fields;
  }

  /**
   * Checks whether a field represents an exportable scalar attribute (non-static and non-collection).
   *
   * @param field the field to inspect
   * @return {@code true} if the field is exportable
   */
  public boolean isExportableScalarField(final Field field) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    if (field.isAnnotationPresent(OneToMany.class)) {
      return false;
    }
    return !field.isAnnotationPresent(ManyToMany.class);
  }

  /**
   * Appends the CSV column header row to the string buffer.
   *
   * @param csvBuilder the CSV string buffer
   * @param fields the list of fields to export
   */
  public void appendCsvHeaderRow(final StringBuilder csvBuilder, final List<Field> fields) {
    csvBuilder.append(CommonConstant.FIELD_ID);
    for (final Field field : fields) {
      csvBuilder.append(CommonConstant.COMMA_SEPARATOR).append(field.getName());
    }
    csvBuilder.append(EnterpriseOperationConstant.CSV_NEWLINE);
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
      final StringBuilder csvBuilder,
      final List<Field> fields,
      final E entityItem) {
    final UUID id = businessRuleEngineHelper.extractEntityId(entityItem);
    csvBuilder.append(escapeCsvCell(String.valueOf(id)));
    for (final Field field : fields) {
      final String cellVal = businessRuleEngineHelper.readFieldAsString(field, entityItem);
      csvBuilder.append(CommonConstant.COMMA_SEPARATOR).append(escapeCsvCell(cellVal));
    }
    csvBuilder.append(EnterpriseOperationConstant.CSV_NEWLINE);
  }

  /**
   * Escapes and quotes special characters in a CSV cell value according to RFC-4180.
   *
   * @param rawValue the unescaped raw string value
   * @return the escaped and quoted CSV cell value
   */
  public String escapeCsvCell(final String rawValue) {
    if (Objects.isNull(rawValue)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String escaped = rawValue.replace(
        EnterpriseOperationConstant.CSV_QUOTE,
        EnterpriseOperationConstant.CSV_ESCAPED_QUOTE
    );
    return EnterpriseOperationConstant.CSV_QUOTE + escaped + EnterpriseOperationConstant.CSV_QUOTE;
  }
}
