package io.github.natswarchuan.roadmap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.EntityBeanMergeUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.QueryGuardrailProperties;
import io.github.natswarchuan.config.resolver.AutoBodyMethodArgumentResolver;
import io.github.natswarchuan.config.resolver.AutoParamMethodArgumentResolver;
import io.github.natswarchuan.config.resolver.AutoVariableMethodArgumentResolver;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.bridge.PureJavaSecurityFilterBridge;
import io.github.natswarchuan.core.controller.AutoAiApi;
import io.github.natswarchuan.core.controller.AutoAnalyticsApi;
import io.github.natswarchuan.core.controller.AutoApiController;
import io.github.natswarchuan.core.controller.AutoBatchApi;
import io.github.natswarchuan.core.controller.AutoExportImportApi;
import io.github.natswarchuan.core.controller.AutoKeysetApi;
import io.github.natswarchuan.core.controller.AutoReadApi;
import io.github.natswarchuan.core.controller.AutoSchemaApi;
import io.github.natswarchuan.core.controller.AutoWorkflowApi;
import io.github.natswarchuan.core.controller.AutoWriteApi;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import io.github.natswarchuan.exception.util.ExceptionClassificationUtil;
import io.github.natswarchuan.module.aop.aspect.AutoCacheAspect;
import io.github.natswarchuan.module.idempotent.exception.IdempotencyException;
import io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper;
import io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto;
import io.github.natswarchuan.module.lock.exception.DistributedLockAcquisitionException;
import io.github.natswarchuan.module.lock.helper.DistributedLockManagerHelper;
import io.github.natswarchuan.roadmap.constant.RoadmapUnitTestConstant;
import io.github.natswarchuan.testapp.entity.Category;
import io.github.natswarchuan.testapp.entity.Product;
import jakarta.persistence.EntityNotFoundException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Unit tests verifying Phase 1 and Phase 2 architectural roadmap upgrades ({@code P1.4}–{@code
 * P2.3}).
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public class RoadmapUpgradesUnitTest {

  @Test
  @DisplayName("P1.4: Active locked mutex is never evicted on expired lease timestamp")
  public void distributedLock_ActiveExpiredMutex_BlocksSecondThreadSafely() throws Exception {
    final DistributedLockManagerHelper lockHelper = new DistributedLockManagerHelper();
    final String lockKey = RoadmapUnitTestConstant.LOCK_KEY_01;
    final CountDownLatch acquiredLatch = new CountDownLatch(RoadmapUnitTestConstant.LATCH_ONE);
    final CountDownLatch releaseLatch = new CountDownLatch(RoadmapUnitTestConstant.LATCH_ONE);
    final Thread holder =
        new Thread(
            () -> {
              final String token = UuidUtil.generateUuidV7String();
              lockHelper.acquireLockWithToken(
                  LockAcquireRequestDto.builder()
                      .lockKey(lockKey)
                      .ownerToken(token)
                      .waitMs(RoadmapUnitTestConstant.MILLIS_1000)
                      .leaseMs(RoadmapUnitTestConstant.MILLIS_1)
                      .build());
              acquiredLatch.countDown();
              try {
                releaseLatch.await(RoadmapUnitTestConstant.SECONDS_3, TimeUnit.SECONDS);
              } catch (final InterruptedException ex) {
                Thread.currentThread().interrupt();
              } finally {
                lockHelper.releaseLockWithToken(lockKey, token);
              }
            });
    holder.start();
    acquiredLatch.await(RoadmapUnitTestConstant.SECONDS_3, TimeUnit.SECONDS);
    Thread.sleep(RoadmapUnitTestConstant.MILLIS_20);
    lockHelper.evictExpiredLeaseIfNeeded(lockKey);
    assertThatThrownBy(
            () ->
                lockHelper.acquireLockWithToken(
                    LockAcquireRequestDto.builder()
                        .lockKey(lockKey)
                        .ownerToken(UuidUtil.generateUuidV7String())
                        .waitMs(RoadmapUnitTestConstant.MILLIS_25)
                        .leaseMs(RoadmapUnitTestConstant.MILLIS_1000)
                        .build()))
        .isInstanceOf(DistributedLockAcquisitionException.class);
    releaseLatch.countDown();
    holder.join(RoadmapUnitTestConstant.MILLIS_2000);
    assertThat(lockHelper.isLocked(lockKey)).isFalse();
  }

  @Test
  @DisplayName("P1.4: Concurrent idempotency requests atomically permit only one worker")
  public void idempotency_ConcurrentIdenticalRequests_PermitsExactlyOne() throws Exception {
    final IdempotencyManagerHelper helper = new IdempotencyManagerHelper();
    final int threadCount = RoadmapUnitTestConstant.THREAD_COUNT_8;
    final CountDownLatch startGate = new CountDownLatch(RoadmapUnitTestConstant.LATCH_ONE);
    final CountDownLatch doneGate = new CountDownLatch(threadCount);
    final AtomicInteger admitted = new AtomicInteger();
    final AtomicInteger conflicts = new AtomicInteger();
    for (int i = CommonConstant.ZERO; i < threadCount; i++) {
      new Thread(
              () -> {
                try {
                  startGate.await(RoadmapUnitTestConstant.SECONDS_3, TimeUnit.SECONDS);
                  final Object hit =
                      helper.evaluateIdempotency(
                          RoadmapUnitTestConstant.IDEM_KEY_01,
                          RoadmapUnitTestConstant.JSON_AMOUNT_TEN,
                          RoadmapUnitTestConstant.SECONDS_60);
                  if (Objects.isNull(hit)) {
                    admitted.incrementAndGet();
                  }
                } catch (final IdempotencyException ex) {
                  conflicts.incrementAndGet();
                } catch (final InterruptedException ex) {
                  Thread.currentThread().interrupt();
                } finally {
                  doneGate.countDown();
                }
              })
          .start();
    }
    startGate.countDown();
    doneGate.await(RoadmapUnitTestConstant.SECONDS_5, TimeUnit.SECONDS);
    assertThat(admitted.get()).isEqualTo(CommonConstant.ONE);
    assertThat(conflicts.get()).isEqualTo(threadCount - CommonConstant.ONE);
  }

  @Test
  @DisplayName("P1.5: Exception classification separates Jakarta 400, Hibernate 409, and EntityNotFound 404")
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public void exceptionClassification_MapsJakartaHibernateAndNotFoundAccurately() {
    final GlobalExceptionHandler handler = new GlobalExceptionHandler(new MessageHelper(null));
    final ConstraintViolationException hibernateEx =
        new ConstraintViolationException(
            RoadmapUnitTestConstant.SQL_UNIQUE_SKU, null, RoadmapUnitTestConstant.CONSTRAINT_UK_SKU);
    final ResponseEntity<?> hibernateResp =
        (ResponseEntity<?>) ExceptionClassificationUtil.dispatchThrowable(handler, hibernateEx);
    assertThat(hibernateResp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

    final jakarta.validation.ConstraintViolationException jakartaEx =
        new jakarta.validation.ConstraintViolationException(
            RoadmapUnitTestConstant.MSG_INVALID_DTO, Collections.emptySet());
    final ResponseEntity<?> jakartaResp =
        (ResponseEntity<?>) ExceptionClassificationUtil.dispatchThrowable(handler, jakartaEx);
    assertThat(jakartaResp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

    final EntityNotFoundException notFoundEx =
        new EntityNotFoundException(RoadmapUnitTestConstant.MSG_ENTITY_NOT_FOUND);
    final ResponseEntity<?> notFoundResp =
        (ResponseEntity<?>) ExceptionClassificationUtil.dispatchThrowable(handler, notFoundEx);
    assertThat(notFoundResp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  @DisplayName("P2.1: PureJavaSecurityFilterBridge preserves existing host SecurityFilterChain entries")
  public void securityBridge_UpdateFilterChains_PreservesHostChainsNonDestructively() {
    final Object hostChain = new Object();
    final Object frameworkChain = new Object();
    final SampleMockFilterChainProxy mockProxy = new SampleMockFilterChainProxy(List.of(hostChain));
    PureJavaSecurityFilterBridge.updateFilterChainProxyChains(mockProxy, frameworkChain);
    assertThat(mockProxy.getFilterChains()).containsExactly(frameworkChain, hostChain);
  }

  @Test
  @DisplayName("P2.2: Optimistic lock conflict raises 409 and keyset helpers behave cleanly")
  public void optimisticLockAndKeysetHelpers_BehaveAccurately() {
    final Product incomingStale =
        Product.builder().id(UuidUtil.generateUuidV7()).version(RoadmapUnitTestConstant.VERSION_1).build();
    final Product existingCurrent =
        Product.builder().id(incomingStale.getId()).version(RoadmapUnitTestConstant.VERSION_2).build();
    assertThatThrownBy(() -> EntityBeanMergeUtil.mergeNonNullProperties(incomingStale, existingCurrent))
        .isInstanceOf(ConflictBusinessException.class);
    assertThat(EntityBeanMergeUtil.resolveKeysetDirection(RoadmapUnitTestConstant.DIR_DESC_LOWER))
        .isEqualTo(CommonConstant.SORT_DESC);
    assertThat(EntityBeanMergeUtil.resolveKeysetDirection(RoadmapUnitTestConstant.DIR_ASC_LOWER))
        .isEqualTo(CommonConstant.SORT_ASC);
    final List<String> trimmed =
        EntityBeanMergeUtil.sliceToPageSize(
            List.of(
                RoadmapUnitTestConstant.SLICE_ITEM_A,
                RoadmapUnitTestConstant.SLICE_ITEM_B,
                RoadmapUnitTestConstant.SLICE_ITEM_C),
            CommonConstant.TWO,
            true);
    assertThat(trimmed)
        .containsExactly(RoadmapUnitTestConstant.SLICE_ITEM_A, RoadmapUnitTestConstant.SLICE_ITEM_B);
    final QueryGuardrailProperties guardrails = new QueryGuardrailProperties();
    assertThat(guardrails.getMaxUnpagedFetchLimit())
        .isEqualTo(RoadmapUnitTestConstant.EXPECTED_MAX_UNPAGED);
    assertThat(guardrails.isEagerFetchSingularRelations()).isTrue();
  }

  @Test
  @DisplayName("P2.2 & P2.3: Capability interfaces, DTO attributes, and named MVC params work")
  public void composableInterfacesAndSpringMvcParams_ResolveCleanly() throws Exception {
    assertThat(AutoReadApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(AutoKeysetApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(AutoAnalyticsApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(AutoSchemaApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(AutoExportImportApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(AutoWriteApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(AutoBatchApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(AutoWorkflowApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(AutoAiApi.class).isAssignableFrom(AutoApiController.class);
    assertThat(
            EntityBeanMergeUtil.resolveGenericEntityFromHierarchy(
                SampleReadOnlyCapabilityController.class))
        .isEqualTo(Product.class);
    assertThat(AutoRestController.class.getMethod(RoadmapUnitTestConstant.ATTR_READ_DTO).getDefaultValue())
        .isEqualTo(Void.class);
    assertThat(AutoRestController.class.getMethod(RoadmapUnitTestConstant.ATTR_CREATE_DTO).getDefaultValue())
        .isEqualTo(Void.class);
    assertThat(AutoRestController.class.getMethod(RoadmapUnitTestConstant.ATTR_UPDATE_DTO).getDefaultValue())
        .isEqualTo(Void.class);

    final Method standardMethod =
        SampleStandardSpringMvcParams.class.getMethod(
            RoadmapUnitTestConstant.METHOD_HANDLE_STANDARD, String.class, String.class, String.class);
    final Method namedMethod =
        SampleStandardSpringMvcParams.class.getMethod(
            RoadmapUnitTestConstant.METHOD_HANDLE_NAMED_STANDARD, String.class, String.class);
    final AutoBodyMethodArgumentResolver bodyResolver =
        new AutoBodyMethodArgumentResolver(new ObjectMapper(), null);
    final AutoParamMethodArgumentResolver paramResolver = new AutoParamMethodArgumentResolver();
    final AutoVariableMethodArgumentResolver varResolver = new AutoVariableMethodArgumentResolver();

    assertThat(bodyResolver.supportsParameter(new MethodParameter(standardMethod, CommonConstant.ZERO)))
        .isTrue();
    final MethodParameter namedParam = new MethodParameter(namedMethod, CommonConstant.ZERO);
    final MethodParameter namedVar = new MethodParameter(namedMethod, CommonConstant.ONE);
    assertThat(paramResolver.supportsParameter(namedParam)).isTrue();
    assertThat(
            paramResolver.resolveParameterName(
                namedParam, paramResolver.resolveAutoParamAnnotation(namedParam)))
        .isEqualTo(RoadmapUnitTestConstant.PARAM_CUSTOM_Q);
    assertThat(varResolver.supportsParameter(namedVar)).isTrue();
    assertThat(
            varResolver.resolveVariableName(
                namedVar, varResolver.resolveAutoVariableAnnotation(namedVar)))
        .isEqualTo(RoadmapUnitTestConstant.VAR_CUSTOM_ID);

    final Method plainHostMethod =
        SamplePlainHostController.class.getMethod(
            "handlePlainHostRequest", String.class, String.class, String.class);
    assertThat(
            bodyResolver.supportsParameter(new MethodParameter(plainHostMethod, CommonConstant.ZERO)))
        .isFalse();
    assertThat(
            paramResolver.supportsParameter(new MethodParameter(plainHostMethod, CommonConstant.ONE)))
        .isFalse();
    assertThat(
            varResolver.supportsParameter(new MethodParameter(plainHostMethod, CommonConstant.TWO)))
        .isFalse();
  }

  @Test
  @DisplayName("Cache: AutoCacheAspect evicts only targeted entity-prefixed cache entries on allEntries=true")
  public void autoCacheAspect_ScopedEviction_PreservesUnrelatedEntities() {
    final AutoCacheAspect aspect = new AutoCacheAspect();
    final Cache<String, Object> region = aspect.resolveOrCreateRegion(CacheConstant.CACHE_ENTITY_BY_ID);
    final String prodKey =
        aspect.namespaceKeyWithTenant(
            Product.class.getName() + CommonConstant.COLON_SEPARATOR + UuidUtil.generateUuidV7());
    final String catKey =
        aspect.namespaceKeyWithTenant(
            Category.class.getName() + CommonConstant.COLON_SEPARATOR + UuidUtil.generateUuidV7());
    region.put(prodKey, RoadmapUnitTestConstant.SAMPLE_CACHE_VAL_A);
    region.put(catKey, RoadmapUnitTestConstant.SAMPLE_CACHE_VAL_B);

    aspect.evictEntityScopedOrRegion(region, new Object[] {Product.class});
    assertThat(region.getIfPresent(prodKey)).isNull();
    assertThat(region.getIfPresent(catKey)).isEqualTo(RoadmapUnitTestConstant.SAMPLE_CACHE_VAL_B);

    final java.util.UUID sharedId = UuidUtil.generateUuidV7();
    final String prodResolved =
        aspect.resolveKnownEntityCacheKey(
            CacheConstant.SPEL_KEY_ENTITY_BY_ID, new Object[] {Product.class, sharedId}, null);
    final String catResolved =
        aspect.resolveKnownEntityCacheKey(
            CacheConstant.SPEL_KEY_ENTITY_BY_ID, new Object[] {Category.class, sharedId}, null);
    assertThat(prodResolved).isEqualTo(Product.class.getName() + CommonConstant.COLON_SEPARATOR + sharedId).isNotEqualTo(catResolved);
    assertThat(aspect.sanitizeResolvedSpelKey(CacheConstant.SPEL_KEY_ENTITY_BY_ID, CacheConstant.SPEL_KEY_ENTITY_BY_ID)).isEmpty();
  }
}
