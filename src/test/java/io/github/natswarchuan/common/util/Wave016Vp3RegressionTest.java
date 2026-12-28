package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.dto.EntityRuleCheckContextDto;
import io.github.natswarchuan.core.helper.DynamicCriteriaPredicateBuilderHelper;
import io.github.natswarchuan.core.util.CriteriaJoinedPaginationUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.aop.aspect.EntityAuditTrailAspect;
import io.github.natswarchuan.module.aop.dto.AuditDispatchContextDto;
import io.github.natswarchuan.module.event.EntityAuditTrailEvent;
import io.github.natswarchuan.module.studio.helper.SampleProtectedEjectEntity;
import io.github.natswarchuan.module.studio.util.DevStudioScriptAndPresetUtil;
import io.github.natswarchuan.module.timetravel.provider.InMemoryAuditTrailStoreProvider;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.PluralAttribute;
import jakarta.persistence.metamodel.SingularAttribute;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Targeted regression tests for Round 11 VP3 P1 fixes covering audit pointcuts/batch/clone,
 * joined pagination Step-2 eager fetches & ancestor plural sort rejection, and flat path guards.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public class Wave016Vp3RegressionTest {

  @Test
  public void testAuditPointcutTargetsRealBatchMethodsAndHandlesBatchAndClone() {
    assertThat(AopConstant.POINTCUT_AUDIT_TRAIL)
        .contains("DynamicEntityCrudService.upsertBatch(..)")
        .contains("DynamicEntityAnalyticsWorkflowService.updateBatchByFilter(..)")
        .doesNotContain("DynamicEntityAnalyticsWorkflowService.batchUpdate(..)")
        .doesNotContain("DynamicEntityAnalyticsWorkflowService.upsertBatch(..)");

    final RuntimeContext context = mock(RuntimeContext.class);
    final EntityManager em = mock(EntityManager.class);
    final InMemoryAuditTrailStoreProvider store = new InMemoryAuditTrailStoreProvider();
    final EntityAuditTrailAspect aspect =
        new EntityAuditTrailAspect(context, new ControllerToApiProperties(), store, em);

    assertThat(aspect.mapMethodToAction(CommonConstant.METHOD_CLONE_ENTITY))
        .isEqualTo(AopConstant.AUDIT_ACTION_CREATE);
    assertThat(
            aspect.capturePreMutationState(
                SampleProtectedEjectEntity.class,
                CommonConstant.METHOD_CLONE_ENTITY,
                new Object[] {SampleProtectedEjectEntity.class, UUID.randomUUID()}))
        .isEmpty();

    final SampleProtectedEjectEntity first = new SampleProtectedEjectEntity();
    final UUID firstId = UUID.randomUUID();
    first.setId(firstId);
    final SampleProtectedEjectEntity second = new SampleProtectedEjectEntity();
    final UUID secondId = UUID.randomUUID();
    second.setId(secondId);

    aspect.dispatchAuditEvent(
        AuditDispatchContextDto.builder()
            .entityClass(SampleProtectedEjectEntity.class)
            .methodName(CommonConstant.METHOD_UPSERT_BATCH)
            .result(List.of(first, second))
            .build());

    assertThat(store.findAuditRecords("SampleProtectedEjectEntity", firstId)).hasSize(1);
    assertThat(store.findAuditRecords("SampleProtectedEjectEntity", secondId)).hasSize(1);
    final ArgumentCaptor<EntityAuditTrailEvent> captor =
        ArgumentCaptor.forClass(EntityAuditTrailEvent.class);
    verify(context, org.mockito.Mockito.times(2)).publishEvent(captor.capture());
    assertThat(captor.getAllValues())
        .extracting(EntityAuditTrailEvent::getEntityId)
        .containsExactly(firstId, secondId);
  }

  @Test
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public void testAssertNotPluralSortPathWalksAncestorsForPluralJoin() {
    final Path<?> leaf = mock(Path.class);
    final Path<?> pluralJoin = mock(Path.class);
    final SingularAttribute leafAttr = mock(SingularAttribute.class);
    final PluralAttribute pluralAttr = mock(PluralAttribute.class);
    when(leaf.getModel()).thenReturn(leafAttr);
    when(leafAttr.isCollection()).thenReturn(false);
    when(leaf.getParentPath()).thenReturn((Path) pluralJoin);
    when(pluralJoin.getModel()).thenReturn(pluralAttr);

    assertThatThrownBy(() -> CriteriaJoinedPaginationUtil.assertNotPluralSortPath(leaf, "items.name"))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public void testHydrateByOrderedIdsReappliesEagerJoinFetches() {
    final EntityManager em = mock(EntityManager.class);
    final DynamicCriteriaPredicateBuilderHelper predicateHelper =
        mock(DynamicCriteriaPredicateBuilderHelper.class);
    final CriteriaBuilder cb = mock(CriteriaBuilder.class);
    final CriteriaQuery<SampleProtectedEjectEntity> cq = mock(CriteriaQuery.class);
    final Root<SampleProtectedEjectEntity> root = mock(Root.class);
    final Path idPath = mock(Path.class);
    final Predicate inPredicate = mock(Predicate.class);
    final TypedQuery<SampleProtectedEjectEntity> typedQuery = mock(TypedQuery.class);

    when(em.getCriteriaBuilder()).thenReturn(cb);
    when(cb.createQuery(SampleProtectedEjectEntity.class)).thenReturn(cq);
    when(cq.from(SampleProtectedEjectEntity.class)).thenReturn(root);
    when(root.get(anyString())).thenReturn(idPath);
    when(idPath.in(any(List.class))).thenReturn(inPredicate);
    when(cq.select(root)).thenReturn(cq);
    when(cq.distinct(true)).thenReturn(cq);
    when(cq.where(any(Predicate[].class))).thenReturn(cq);
    when(em.createQuery(cq)).thenReturn(typedQuery);
    when(typedQuery.getResultList()).thenReturn(List.of());

    final DynamicQueryRequestDto req =
        DynamicQueryRequestDto.builder().expandRelations(List.of("merchant")).build();
    final List<SampleProtectedEjectEntity> rows =
        CriteriaJoinedPaginationUtil.hydrateByOrderedIds(
            em,
            predicateHelper,
            EntityRuleCheckContextDto.builder()
                .entityClass(SampleProtectedEjectEntity.class)
                .source(req)
                .target(List.of(UUID.randomUUID()))
                .build());
    assertThat(rows).isEmpty();
    verify(predicateHelper)
        .applyEagerJoinFetches(eq(root), eq(SampleProtectedEjectEntity.class), eq(req));
    assertThat(
            DevStudioScriptAndPresetUtil.isMatchingOpenApiPath(
                "/api/v1/items/count", "/api/v1/items", "/api/v1/items/"))
        .isTrue();
    assertThat(
            DevStudioScriptAndPresetUtil.isMatchingOpenApiPath(
                "/api/v1/items-other", "/api/v1/items", "/api/v1/items/"))
        .isFalse();
  }
}
