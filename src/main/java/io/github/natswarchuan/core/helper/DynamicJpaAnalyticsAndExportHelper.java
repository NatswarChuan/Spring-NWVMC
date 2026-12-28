package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.common.util.CriteriaNumericTupleUtil;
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
import java.io.IOException;
import java.io.Writer;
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
    final List<E> records = jpaExecutionHelper.fetchMatchingRecords(entityClass, topQuery, true);
    return AnalyticsExportSecurityUtil.detachAndMask(
        entityManager, fieldSecurityMaskingHelper, records);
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
    final String groupField = validateAnalyticsParam(queryParams, ApiEndpointConstant.PARAM_GROUP_FIELD, ApiEndpointConstant.PARAM_GROUP_BY);
    final String valueField = validateAnalyticsParam(queryParams, ApiEndpointConstant.PARAM_VALUE_FIELD, ApiEndpointConstant.PARAM_FIELD);
    AnalyticsExportSecurityUtil.assertCallerCanViewField(entityClass, groupField, fieldSecurityMaskingHelper);
    AnalyticsExportSecurityUtil.assertCallerCanViewField(entityClass, valueField, fieldSecurityMaskingHelper);
    final CriteriaQuery<Tuple> cq = buildGroupByTupleQuery(entityClass, queryRequest, new String[] {groupField, valueField});
    final List<Tuple> tuples =
        entityManager.createQuery(cq).setMaxResults(predicateBuilderHelper.resolveMaxUnpagedFetchLimit()).getResultList();
    return mapTuplesToGroupByDtos(groupField, valueField, tuples);
  }

  /** Resolves and validates a required analytics field query parameter alias. */
  public String validateAnalyticsParam(
      final Map<String, String> queryParams, final String primaryKey, final String aliasKey) {
    if (Objects.isNull(queryParams)) {
      throw new InvalidParameterException(primaryKey, CommonConstant.EMPTY_STRING);
    }
    final String resolved = AnalyticsExportSecurityUtil.resolveParamAlias(queryParams, primaryKey, aliasKey);
    if (!businessRuleEngineHelper.isNotBlankString(resolved)) {
      throw new InvalidParameterException(primaryKey, CommonConstant.EMPTY_STRING);
    }
    return resolved.trim();
  }

  /** Constructs the JPA Criteria tuple query for grouped aggregate metrics. */
  public <E> CriteriaQuery<Tuple> buildGroupByTupleQuery(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest, final String[] fields) {
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<Tuple> cq = cb.createTupleQuery();
    final Root<E> root = cq.from(entityClass);
    final List<Predicate> predicates = predicateBuilderHelper.buildAllPredicates(cb, root, queryRequest);
    final Path<?> groupPath = predicateBuilderHelper.resolveAttributePath(root, fields[CommonConstant.ZERO]);
    final Path<?> valuePath = predicateBuilderHelper.resolveAttributePath(root, fields[CommonConstant.ONE]);
    assertNumericAnalyticsField(valuePath, fields[CommonConstant.ONE]);
    final Expression<BigDecimal> decimalExpr = valuePath.as(BigDecimal.class);
    cq.multiselect(groupPath, cb.count(root), cb.sum(decimalExpr), cb.avg(valuePath.as(Double.class)), cb.min(decimalExpr), cb.max(decimalExpr))
        .where(predicates.toArray(new Predicate[CommonConstant.ZERO])).groupBy(groupPath);
    return cq;
  }

  /** Rejects non-numeric {@code valueField} targets for SUM/AVG/MIN/MAX analytics with 400. */
  public void assertNumericAnalyticsField(final Path<?> valuePath, final String valueField) {
    AnalyticsExportSecurityUtil.assertNumericAnalyticsField(valuePath, valueField);
  }

  /** Maps criteria {@link Tuple} rows into {@link GroupByAnalyticsDto} objects. */
  public List<GroupByAnalyticsDto> mapTuplesToGroupByDtos(
      final String groupField,
      final String valueField,
      final List<Tuple> tuples) {
    return CriteriaNumericTupleUtil.mapTuplesToGroupByDtos(groupField, valueField, tuples);
  }

  /** Normalizes nullable {@link Double} average into two-decimal {@link BigDecimal}. */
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
   * Streams detached, field-masked entity records as RFC-4180 CSV directly into a {@link Writer}.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param queryRequest dynamic filter and sorting parameters
   * @param writer destination output writer
   * @throws IOException when writing fails
   */
  public <E> void executeCsvExport(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest,
      final Writer writer)
      throws IOException {
    Objects.requireNonNull(writer);
    final List<Field> exportFields = CsvExportFormattingUtil.collectExportableFields(entityClass);
    final StringBuilder rowBuffer = new StringBuilder();
    CsvExportFormattingUtil.appendCsvHeaderRow(rowBuffer, exportFields);
    writer.write(rowBuffer.toString());
    final int pageSize = AnalyticsExportSecurityUtil.resolveExportSliceSize();
    String cursor = null;
    boolean hasMore = true;
    while (hasMore) {
      final DynamicQueryRequestDto pageReq = queryRequest.toBuilder()
          .sortField(CommonConstant.FIELD_ID).sortDirection(CommonConstant.SORT_ASC)
          .size(pageSize).afterCursorId(cursor).build();
      final io.github.natswarchuan.common.response.PageResponse<E> slice =
          jpaExecutionHelper.executeKeysetQuery(entityClass, pageReq);
      writeCsvSliceRows(writer, exportFields,
          AnalyticsExportSecurityUtil.detachAndMask(entityManager, fieldSecurityMaskingHelper, slice.getContent()));
      writer.flush();
      jpaExecutionHelper.clearPersistenceContext();
      hasMore = slice.isHasNext();
      cursor = slice.getNextCursorId();
      if (Objects.isNull(cursor)) {
        hasMore = false;
      }
    }
  }

  /** Writes one page of masked entity records as RFC-4180 CSV rows without buffering all rows. */
  public <E> void writeCsvSliceRows(
      final Writer writer, final List<Field> exportFields, final List<E> records)
      throws IOException {
    final StringBuilder rowBuffer = new StringBuilder();
    for (final E entityItem : records) {
      rowBuffer.setLength(CommonConstant.ZERO);
      appendCsvDataRow(rowBuffer, exportFields, entityItem);
      writer.write(rowBuffer.toString());
    }
  }

  /** Appends an individual entity data row to the CSV buffer. */
  public <E> void appendCsvDataRow(
      final StringBuilder csvBuilder, final List<Field> fields, final E entityItem) {
    final UUID id = businessRuleEngineHelper.extractEntityId(entityItem);
    final List<String> cellValues = new ArrayList<>();
    for (final Field field : fields) {
      cellValues.add(businessRuleEngineHelper.readFieldAsString(field, entityItem));
    }
    CsvExportFormattingUtil.appendFormattedCsvRow(csvBuilder, String.valueOf(id), cellValues);
  }

  /** Escapes and quotes special characters in a CSV cell value according to RFC-4180. */
  public String escapeCsvCell(final String rawValue) {
    return CsvExportFormattingUtil.escapeCsvCell(rawValue);
  }
}
