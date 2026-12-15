package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.util.CustomSqlResultMappingUtil;
import io.github.natswarchuan.common.util.EntityNumericWorkflowUtil;
import io.github.natswarchuan.common.util.OpenApiSchemaSynthesisUtil;
import io.github.natswarchuan.common.util.SpelExpressionEvaluationUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.constant.Step2BTestConstant;
import io.github.natswarchuan.core.customsql.util.CustomSqlParameterParserUtil;
import io.github.natswarchuan.core.proxy.dto.ProxyThreadLocalSnapshotDto;
import io.github.natswarchuan.core.proxy.util.ProxyThreadLocalContextUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.fixture.SampleStep2BEntityFixture;
import io.github.natswarchuan.module.cache.bridge.SpringCacheManagerBridge;
import io.github.natswarchuan.module.cache.http.util.HttpEtagUtil;
import io.github.natswarchuan.module.cache.util.SpringCacheTierOpsUtil;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import io.github.natswarchuan.module.event.OutboxEvent;
import io.github.natswarchuan.module.event.provider.OutboxEventDispatcherProvider;
import io.github.natswarchuan.module.event.util.OutboxDispatchPhaseUtil;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.provider.IdempotentRecordExpiryProvider;
import io.github.natswarchuan.module.idempotent.util.IdempotentClaimFencingUtil;
import io.github.natswarchuan.module.schema.constant.ZodSchemaConstant;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.support.CompositeCacheManager;

/**
 * Step 2B Batch 2B-2 verification covering two-tier caching, detached cycle masking, custom SQL
 * parameter boundary parsing, idempotency fencing, outbox 2-phase dispatch, primitive numeric
 * workflows, ETag matching, Zod/OpenAPI schema synthesis, and nested ThreadLocal restoration.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@DisplayName("Step 2B Cache, Outbox, Fencing & Security Batch 2B-2 Tests")
public class Step2BCacheOutboxAndSecurityTest {

  @Test
  @DisplayName("SpringCacheManagerBridge backfills L1 on L2 hit and clears Caffeine prefix cleanly")
  public void springCacheBridge_BackfillsL1AndEvictsPrefixesAcrossTiers() {
    final CaffeineCacheManager l1 =
        new CaffeineCacheManager(Step2BTestConstant.CACHE_REGION_PRODUCTS);
    final ConcurrentMapCacheManager l2 =
        new ConcurrentMapCacheManager(Step2BTestConstant.CACHE_REGION_PRODUCTS);
    final CompositeCacheManager composite = new CompositeCacheManager(l1, l2);
    composite.afterPropertiesSet();

    l2.getCache(Step2BTestConstant.CACHE_REGION_PRODUCTS)
        .put(Step2BTestConstant.CACHE_KEY_PRODUCT_42, Step2BTestConstant.CACHED_VALUE_PRIMARY);
    final List<Cache> caches =
        SpringCacheManagerBridge.resolveRegionCaches(
            composite, Step2BTestConstant.CACHE_REGION_PRODUCTS);
    final String loaded =
        SpringCacheManagerBridge.getValueAcrossTiers(
            caches, Step2BTestConstant.CACHE_KEY_PRODUCT_42);
    assertThat(loaded).isEqualTo(Step2BTestConstant.CACHED_VALUE_PRIMARY);
    assertThat(
            l1.getCache(Step2BTestConstant.CACHE_REGION_PRODUCTS)
                .get(Step2BTestConstant.CACHE_KEY_PRODUCT_42, String.class))
        .isEqualTo(Step2BTestConstant.CACHED_VALUE_PRIMARY);

    SpringCacheTierOpsUtil.putValueAcrossTiers(
        caches, Step2BTestConstant.CACHE_KEY_ORDER_9, Step2BTestConstant.CACHED_VALUE_OTHER);
    SpringCacheTierOpsUtil.evictPrefixOrClearTiers(
        caches, Step2BTestConstant.CACHE_PREFIX_PRODUCT);
    assertThat(
            l1.getCache(Step2BTestConstant.CACHE_REGION_PRODUCTS)
                .get(Step2BTestConstant.CACHE_KEY_PRODUCT_42))
        .isNull();
    assertThat(
            l1.getCache(Step2BTestConstant.CACHE_REGION_PRODUCTS)
                .get(Step2BTestConstant.CACHE_KEY_ORDER_9, String.class))
        .isEqualTo(Step2BTestConstant.CACHED_VALUE_OTHER);
  }

  @Test
  @DisplayName("FieldSecurityMaskingHelper maskDetachedCopy does not mutate source and breaks cycles")
  public void fieldSecurity_DetachedMaskingPreservesManagedEntityAndBreaksCycles() {
    final SampleStep2BEntityFixture entity =
        SampleStep2BEntityFixture.builder()
            .id(UuidUtil.generateUuidV7())
            .internalNote(Step2BTestConstant.CLASSIFIED_NOTE)
            .build();
    entity.setSelfRef(entity);

    final FieldSecurityMaskingHelper helper =
        new FieldSecurityMaskingHelper(new ControllerToApiProperties(), null);
    final SampleStep2BEntityFixture masked = helper.maskDetachedCopy(entity);

    assertThat(masked).isNotSameAs(entity);
    assertThat(entity.getInternalNote()).isEqualTo(Step2BTestConstant.CLASSIFIED_NOTE);
    assertThat(masked.getInternalNote()).isNotEqualTo(Step2BTestConstant.CLASSIFIED_NOTE);
    assertThat(masked.getSelfRef()).isSameAs(masked);
  }

  @Test
  @DisplayName("CustomSqlParameterParserUtil strips quoted literals and matches exact parameter tokens")
  public void customSqlParameterParser_IgnoresLiteralsAndPrefixOverlaps() {
    assertThat(
            CustomSqlParameterParserUtil.containsNamedParameter(
                Step2BTestConstant.SQL_QUOTED_LITERAL_MISMATCH, Step2BTestConstant.PARAM_ID))
        .isFalse();
    assertThat(
            CustomSqlParameterParserUtil.containsNamedParameter(
                Step2BTestConstant.SQL_QUOTED_LITERAL_MATCH, Step2BTestConstant.PARAM_ID))
        .isTrue();
  }

  @Test
  @DisplayName("IdempotentRecordExpiryProvider and IdempotentClaimFencingUtil honor TTL and claim ownership")
  public void idempotencyExpiryAndFencing_EnforcesPerEntryTtlAndClaimToken() {
    final Instant future =
        Instant.now().plusSeconds(TimeUnit.MINUTES.toSeconds(CommonConstant.ONE));
    final IdempotentRecordDto active =
        IdempotentRecordDto.builder()
            .idempotencyKey(Step2BTestConstant.IDEMPOTENCY_KEY_1)
            .payloadHash(Step2BTestConstant.PAYLOAD_HASH_1)
            .claimToken(Step2BTestConstant.CLAIM_TOKEN_A)
            .expiresAt(future)
            .build();
    final IdempotentRecordDto staleOverwrite =
        IdempotentRecordDto.builder()
            .idempotencyKey(Step2BTestConstant.IDEMPOTENCY_KEY_1)
            .payloadHash(Step2BTestConstant.PAYLOAD_HASH_1)
            .claimToken(Step2BTestConstant.CLAIM_TOKEN_B)
            .expiresAt(future.plusSeconds(CommonConstant.TEN))
            .build();

    final IdempotentRecordExpiryProvider expiry = new IdempotentRecordExpiryProvider();
    final long remaining =
        expiry.expireAfterCreate(Step2BTestConstant.IDEMPOTENCY_KEY_1, active, System.nanoTime());
    assertThat(remaining).isGreaterThan(TimeUnit.SECONDS.toNanos(CommonConstant.DEFAULT_PAGE_SIZE));

    assertThat(IdempotentClaimFencingUtil.applyFencedCompletion(active, staleOverwrite, Instant.now()))
        .isSameAs(active);
  }

  @Test
  @DisplayName("OutboxDispatchPhaseUtil dispatches detached outbox rows without active DB locks")
  public void outboxDispatchPhaseUtil_DispatchesAndMarksPublished() throws Exception {
    final OutboxEvent row =
        OutboxEvent.builder()
            .aggregateType(Step2BTestConstant.AGGREGATE_SHOP_ORDER)
            .aggregateId(UuidUtil.generateUuidV7().toString())
            .eventType(Step2BTestConstant.OUTBOX_EVENT_CREATED)
            .payload(Step2BTestConstant.EMPTY_JSON_PAYLOAD)
            .traceId(UuidUtil.generateUuidV7().toString())
            .status(EventConstant.OUTBOX_STATUS_PROCESSING)
            .retryCount(CommonConstant.ZERO)
            .build();
    final OutboxEventDispatcherProvider dispatcher = mock(OutboxEventDispatcherProvider.class);
    when(dispatcher.dispatch(eq(row), anyMap())).thenReturn(true);
    OutboxDispatchPhaseUtil.dispatchClaimedOutsideTransaction(List.of(row), List.of(dispatcher));

    verify(dispatcher).dispatch(eq(row), anyMap());
    assertThat(row.getStatus()).isEqualTo(EventConstant.OUTBOX_STATUS_PUBLISHED);
  }

  @Test
  @DisplayName("EntityNumericWorkflowUtil writes primitive int/long/double and rejects overflow")
  public void entityNumericWorkflow_SupportsPrimitivesAndRejectsFractionOverflow()
      throws Exception {
    final SampleStep2BEntityFixture fixture = new SampleStep2BEntityFixture();
    final Field intField =
        SampleStep2BEntityFixture.class.getDeclaredField(Step2BTestConstant.FIELD_PRIMITIVE_INT);
    final Field longField =
        SampleStep2BEntityFixture.class.getDeclaredField(Step2BTestConstant.FIELD_PRIMITIVE_LONG);
    final Field doubleField =
        SampleStep2BEntityFixture.class.getDeclaredField(Step2BTestConstant.FIELD_PRIMITIVE_DOUBLE);

    EntityNumericWorkflowUtil.writeConvertedNumericValue(intField, fixture, BigDecimal.TEN);
    EntityNumericWorkflowUtil.writeConvertedNumericValue(
        longField, fixture, BigDecimal.valueOf(Step2BTestConstant.SAMPLE_LONG_VALUE));
    EntityNumericWorkflowUtil.writeConvertedNumericValue(
        doubleField, fixture, new BigDecimal(Step2BTestConstant.SAMPLE_DOUBLE_STRING));
    assertThat(fixture.getPrimitiveIntCount()).isEqualTo(CommonConstant.TEN);
    assertThat(fixture.getPrimitiveLongCount()).isEqualTo(Step2BTestConstant.SAMPLE_LONG_VALUE);
    assertThat(fixture.getPrimitiveDoubleScore()).isEqualTo(Step2BTestConstant.SAMPLE_DOUBLE_VALUE);

    assertThatThrownBy(
            () ->
                EntityNumericWorkflowUtil.writeConvertedNumericValue(
                    intField,
                    fixture,
                    new BigDecimal(Step2BTestConstant.INVALID_FRACTION_STRING)))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("HttpEtagUtil matches comma-separated and wildcard headers and Zod preamble exposes page types")
  public void etagAndZodPreamble_MatchHttpSpecAndClientContract() {
    assertThat(
            HttpEtagUtil.isIfNoneMatchMatching(
                Step2BTestConstant.HEADER_IF_NONE_MATCH_MULTI, Step2BTestConstant.ETAG_V2))
        .isTrue();
    assertThat(
            HttpEtagUtil.isIfNoneMatchMatching(
                Step2BTestConstant.ETAG_WILDCARD, Step2BTestConstant.ETAG_V2))
        .isTrue();
    assertThat(ZodSchemaConstant.CLIENT_TYPES_PREAMBLE)
        .contains(
            Step2BTestConstant.ZOD_PROP_PAGE_NUMBER,
            Step2BTestConstant.ZOD_PROP_PAGE_SIZE,
            Step2BTestConstant.ZOD_PROP_HAS_NEXT,
            Step2BTestConstant.ZOD_PROP_NEXT_CURSOR_ID,
            Step2BTestConstant.ZOD_PROP_CODE_STRING);
  }

  @Test
  @DisplayName("OpenApiSchemaSynthesisUtil marks masked fields and ProxyThreadLocalContextUtil restores outer state")
  public void openApiSchemaAndNestedThreadLocal_PreserveIsolation() throws Exception {
    OpenApiSchemaSynthesisUtil.registerSchemaClass(SampleStep2BEntityFixture.class);
    final OpenAPI openApi = new OpenAPI();
    OpenApiSchemaSynthesisUtil.populateRegisteredEntitySchemas(openApi);
    final Schema<?> schema =
        openApi.getComponents().getSchemas().get(Step2BTestConstant.FIXTURE_SCHEMA_NAME);
    assertThat(schema).isNotNull();
    assertThat(schema.getProperties().get(Step2BTestConstant.FIELD_INTERNAL_NOTE).getNullable())
        .isTrue();
    assertThat(schema.getProperties().get(Step2BTestConstant.FIELD_INTERNAL_NOTE).getExtensions())
        .containsKey(OpenApiConstant.EXT_FIELD_SECURITY_MASKED);

    DataSourceContextHolder.setDataSourceKey(Step2BTestConstant.DS_OUTER);
    final Method method =
        CustomSqlResultMappingUtil.class.getMethod(
            Step2BTestConstant.METHOD_TO_CAMEL_CASE, String.class);
    final ProxyThreadLocalSnapshotDto outer =
        ProxyThreadLocalContextUtil.bindAndCapturePrevious(
            String.class, method, new String[CommonConstant.ZERO]);
    try {
      DataSourceContextHolder.setDataSourceKey(Step2BTestConstant.DS_INNER);
      assertThat(SpelExpressionEvaluationUtil.resolveParameterNames(method)).isNotNull();
    } finally {
      ProxyThreadLocalContextUtil.restorePrevious(outer);
    }
    assertThat(DataSourceContextHolder.peekDataSourceKey()).isEqualTo(Step2BTestConstant.DS_OUTER);
    assertThat(ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.get()).isNull();
    DataSourceContextHolder.clear();
  }
}
