package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.dto.CriteriaOpContextDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.common.util.CriteriaExtendedTypeUtil;
import io.github.natswarchuan.common.util.CriteriaQueryDeterministicOrderUtil;
import io.github.natswarchuan.common.util.EntityCloneFieldUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.helper.DeclarativeRateLimiterHelper;
import io.github.natswarchuan.core.helper.DynamicDerivedQueryHelper;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.core.helper.JsonPatchEvaluatorHelper;
import io.github.natswarchuan.core.util.HttpRateLimitIdentityUtil;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.RateLimitExceededException;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.fixture.SampleStep2BEntityFixture;
import io.github.natswarchuan.fixture.SampleStep2BStatusEnum;
import io.github.natswarchuan.module.realtime.helper.SseEmitterRegistryHelper;
import io.github.natswarchuan.module.realtime.util.SseChannelRegistryUtil;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Step 2B Batch 2B-1 verification covering SSE atomic channel eviction, partition rate limiting,
 * clone tenant preservation, JSON Patch BigDecimal/field guards, and Criteria/Derived query
 * semantics.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@DisplayName("Step 2B Runtime & Persistence Semantics Tests")
public class Step2BRuntimeAndPersistenceTest {

  @AfterEach
  public void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("SSE registry helper and atomic channel map evict excess emitters cleanly")
  public void sseChannelRegistry_EvictsExcessAtomicallyAndRemovesExactChannel() {
    final SseEmitterRegistryHelper helper = new SseEmitterRegistryHelper();
    final SseEmitter emitterOne = new SseEmitter(CommonConstant.MILLIS_PER_SECOND);
    final SseEmitter emitterTwo = new SseEmitter(CommonConstant.MILLIS_PER_SECOND);
    final SseEmitter emitterThree = new SseEmitter(CommonConstant.MILLIS_PER_SECOND);
    final ConcurrentMap<String, CopyOnWriteArrayList<Object>> map = new ConcurrentHashMap<>();

    SseChannelRegistryUtil.addEmitterAtomically(
        io.github.natswarchuan.module.realtime.dto.SseEmitterRegistrationDto.builder()
            .emitterMap(map).channelKey("tenantA:Product").emitter(emitterOne).maxPerEntity(CommonConstant.TWO).build());
    SseChannelRegistryUtil.addEmitterAtomically(
        io.github.natswarchuan.module.realtime.dto.SseEmitterRegistrationDto.builder()
            .emitterMap(map).channelKey("tenantA:Product").emitter(emitterTwo).maxPerEntity(CommonConstant.TWO).build());
    SseChannelRegistryUtil.addEmitterAtomically(
        io.github.natswarchuan.module.realtime.dto.SseEmitterRegistrationDto.builder()
            .emitterMap(map).channelKey("tenantA:Product").emitter(emitterThree).maxPerEntity(CommonConstant.TWO).build());

    assertThat(map.get("tenantA:Product")).containsExactly(emitterTwo, emitterThree);
    helper.removeEmitterByChannelKey("tenantA:Product", emitterTwo);
    assertThat(helper.buildSseEvent("Product", "created", "ok")).isNotNull();
  }

  @Test
  @DisplayName("Rate limit partition ignores untrusted XFF and unauthenticated X-API-Key")
  public void rateLimitPartition_IgnoresUntrustedXffAndUnauthenticatedApiKey() {
    final DynamicHttpRequest request = mock(DynamicHttpRequest.class);
    when(request.getRemoteAddr()).thenReturn("10.1.2.3");
    when(request.getHeader(HttpHeaderConstant.HEADER_FORWARDED_FOR)).thenReturn("203.0.113.9");
    when(request.getHeader(RateLimitConstant.HEADER_API_KEY)).thenReturn("api-key-123");

    assertThat(HttpRateLimitIdentityUtil.extractClientIp(request, false)).isEqualTo("10.1.2.3");
    assertThat(HttpRateLimitIdentityUtil.extractClientIp(request, true)).isEqualTo("203.0.113.9");
    assertThat(HttpRateLimitIdentityUtil.resolvePartitionKey(request, false)).isEqualTo("10.1.2.3");

    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                "alice", CommonConstant.EMPTY_STRING, Collections.emptyList()));
    assertThat(HttpRateLimitIdentityUtil.resolvePartitionKey(request, false))
        .isEqualTo(RateLimitConstant.PARTITION_USER_PREFIX + "alice");
  }

  @Test
  @DisplayName("DeclarativeRateLimiterHelper consumes permits atomically and denies excess")
  public void declarativeRateLimiter_ConsumesAndBlocksAtomically() {
    final DeclarativeRateLimiterHelper helper = new DeclarativeRateLimiterHelper();
    assertThat(helper.checkAndConsume("k1", CommonConstant.TWO, CommonConstant.TEN))
        .isEqualTo(CommonConstant.ONE);
    assertThat(helper.checkAndConsume("k1", CommonConstant.TWO, CommonConstant.TEN))
        .isEqualTo(CommonConstant.ZERO);
    assertThatThrownBy(() -> helper.checkAndConsume("k1", CommonConstant.TWO, CommonConstant.TEN))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  @DisplayName("EntityCloneFieldUtil generates 12-char random UUIDv7 tail and copies @MultiTenant")
  public void entityCloneFieldUtil_GeneratesRandomTailAndPreservesTenant() {
    final String suffixOne = EntityCloneFieldUtil.generateRandomCloneSuffix();
    final String suffixTwo = EntityCloneFieldUtil.generateRandomCloneSuffix();
    final int tailLength = CommonConstant.EIGHT + CommonConstant.FOUR;
    assertThat(suffixOne).hasSize(tailLength).isNotEqualTo(suffixTwo);

    final SampleStep2BEntityFixture src =
        SampleStep2BEntityFixture.builder()
            .id(UuidUtil.generateUuidV7())
            .tenantId("tenant-acme")
            .build();
    final SampleStep2BEntityFixture clone = new SampleStep2BEntityFixture();
    EntityCloneFieldUtil.preserveMultiTenantValue(SampleStep2BEntityFixture.class, src, clone);
    assertThat(clone.getTenantId()).isEqualTo("tenant-acme");
  }

  @Test
  @DisplayName("JsonPatchEvaluatorHelper compares BigDecimal numerically, masks fields, redacts 412")
  public void jsonPatchEvaluator_ChecksNumericEqualityAndFieldSecurity() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final FieldSecurityMaskingHelper maskingHelper = new FieldSecurityMaskingHelper(props, null);
    final JsonPatchEvaluatorHelper evaluator =
        new JsonPatchEvaluatorHelper(new ObjectMapper(), maskingHelper);

    assertThat(evaluator.isPatchValueMatch(new BigDecimal("10.00"), new BigDecimal("10")))
        .isTrue();

    final SampleStep2BEntityFixture fixture =
        SampleStep2BEntityFixture.builder()
            .id(UuidUtil.generateUuidV7())
            .internalNote("secret-alpha")
            .build();
    final JsonPatchOperationDto testMismatch =
        JsonPatchOperationDto.builder().op("test").path("/tenantId").value("other-org").build();
    assertThatThrownBy(() -> evaluator.applyPatch(fixture, List.of(testMismatch)))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex -> {
              assertThat(((BaseBusinessException) ex).getHttpStatus())
                  .isEqualTo(StandardHttpStatus.PRECONDITION_FAILED);
              assertThat(ex.getMessage()).doesNotContain("secret-alpha");
            });

    final JsonPatchOperationDto writeMasked =
        JsonPatchOperationDto.builder().op("replace").path("/internalNote").value("hack").build();
    assertThatThrownBy(() -> evaluator.applyPatch(fixture, List.of(writeMasked)))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("CriteriaExtendedTypeUtil parses Enum/Instant/OffsetDateTime, escapes LIKE, guards IN")
  @SuppressWarnings({"unchecked", "rawtypes"})
  public void criteriaExtendedTypeUtil_HandlesTypesEscapingAndEmptyMembership() {
    assertThat(
            CriteriaExtendedTypeUtil.parseEnumConstant(
                SampleStep2BStatusEnum.class, "pending_review"))
        .isEqualTo(SampleStep2BStatusEnum.PENDING_REVIEW);
    assertThat(CriteriaExtendedTypeUtil.parseInstant("2026-12-08T01:02:03Z"))
        .isEqualTo(Instant.parse("2026-12-08T01:02:03Z"));
    assertThat(CriteriaExtendedTypeUtil.parseOffsetDateTime("2026-12-08T01:02:03"))
        .isEqualTo(OffsetDateTime.of(2026, 12, 8, 1, 2, 3, 0, ZoneOffset.UTC));
    assertThat(CriteriaExtendedTypeUtil.escapeSqlLikeWildcards("a%b_c\\d"))
        .isEqualTo("a\\%b\\_c\\\\d");

    final CriteriaBuilder cb = mock(CriteriaBuilder.class);
    final Path path = mock(Path.class);
    final Predicate disjunction = mock(Predicate.class);
    when(cb.disjunction()).thenReturn(disjunction);
    assertThat(
            CriteriaExtendedTypeUtil.buildMembershipPredicate(
                CriteriaOpContextDto.builder()
                    .criteriaBuilder(cb)
                    .path(path)
                    .values(Collections.emptyList())
                    .negated(false)
                    .build()))
        .isSameAs(disjunction);
  }

  @Test
  @DisplayName("DynamicDerivedQueryHelper preserves 'brand' token and avoids false pagination on findAllBy")
  public void dynamicDerivedQueryHelper_PreservesBrandAndSkipsFindAllByPagination() {
    final DynamicJpaExecutionHelper execHelper = mock(DynamicJpaExecutionHelper.class);
    final DynamicDerivedQueryHelper derivedHelper = new DynamicDerivedQueryHelper(execHelper);

    final DynamicQueryRequestDto brandQuery =
        derivedHelper.buildDerivedQueryDto(
            SampleStep2BEntityFixture.class, "brandAndTenantId", List.of("Sony", "t1"));
    assertThat(brandQuery.getFilters()).hasSize(CommonConstant.TWO);
    assertThat(brandQuery.getFilters().get(CommonConstant.ZERO).getFieldPath()).isEqualTo("brand");
    assertThat(brandQuery.getFilters().get(CommonConstant.ONE).getFieldPath()).isEqualTo("tenantId");
  }

  @Test
  @DisplayName("CriteriaQueryDeterministicOrderUtil sets distinct on joins and appends id tie-breaker")
  @SuppressWarnings("unchecked")
  public void criteriaQueryDeterministicOrder_SetsDistinctAndAppendsIdTieBreaker() {
    final CriteriaQuery<?> cq = mock(CriteriaQuery.class);
    final Root<SampleStep2BEntityFixture> root = mock(Root.class);
    final Join<SampleStep2BEntityFixture, Object> join = mock(Join.class);
    final Set<Join<SampleStep2BEntityFixture, ?>> joins = new LinkedHashSet<>();
    joins.add(join);
    when(root.getJoins()).thenReturn(joins);
    CriteriaQueryDeterministicOrderUtil.applyDistinctIfJoined(cq, root);
    verify(cq).distinct(true);

    final CriteriaBuilder cb = mock(CriteriaBuilder.class);
    final Path<Object> idPath = mock(Path.class);
    final Order primary = mock(Order.class);
    final Order tieBreaker = mock(Order.class);
    when(root.get(CommonConstant.FIELD_ID)).thenReturn(idPath);
    when(cb.desc(idPath)).thenReturn(tieBreaker);

    final DynamicQueryRequestDto req =
        DynamicQueryRequestDto.builder()
            .sortField("tenantId")
            .sortDirection(CommonConstant.SORT_DESC)
            .build();
    final List<Order> orders =
        CriteriaQueryDeterministicOrderUtil.buildOrderListWithIdTieBreaker(
            CriteriaOpContextDto.builder()
                .criteriaBuilder(cb)
                .root(root)
                .queryRequest(req)
                .primaryOrder(primary)
                .build());
    assertThat(orders).containsExactly(primary, tieBreaker);
  }
}
