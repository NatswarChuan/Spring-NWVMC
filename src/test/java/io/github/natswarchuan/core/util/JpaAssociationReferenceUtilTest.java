package io.github.natswarchuan.core.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.roadmap.constant.RoadmapUnitTestConstant;
import io.github.natswarchuan.testapp.entity.Category;
import io.github.natswarchuan.testapp.entity.Product;
import jakarta.persistence.EntityManager;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.proxy.HibernateProxy;
import org.hibernate.proxy.LazyInitializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link JpaAssociationReferenceUtil} FK stub detection and managed proxy
 * resolution via {@link EntityManager#getReference}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public class JpaAssociationReferenceUtilTest {

  @Test
  @DisplayName("Detects singular association fields and detached FK stubs accurately")
  public void detectsSingularFieldsAndStubReferences() throws Exception {
    final Field categoryField =
        Product.class.getDeclaredField(RoadmapUnitTestConstant.FIELD_CATEGORY);
    final Field skuField = Product.class.getDeclaredField(RoadmapUnitTestConstant.FIELD_SKU);
    assertThat(JpaAssociationReferenceUtil.isSingularAssociationField(categoryField)).isTrue();
    assertThat(JpaAssociationReferenceUtil.isSingularAssociationField(skuField)).isFalse();

    final Category stub = Category.builder().id(UuidUtil.generateUuidV7()).build();
    final Category persisted =
        Category.builder()
            .id(UuidUtil.generateUuidV7())
            .version(RoadmapUnitTestConstant.VERSION_1)
            .build();
    final Category transientEntity = new Category();
    assertThat(JpaAssociationReferenceUtil.isDetachedStubReference(stub)).isTrue();
    assertThat(JpaAssociationReferenceUtil.isDetachedStubReference(persisted)).isFalse();
    assertThat(JpaAssociationReferenceUtil.isDetachedStubReference(transientEntity)).isFalse();
    assertThat(JpaAssociationReferenceUtil.isDetachedStubReference(null)).isFalse();
  }

  @Test
  @DisplayName("Allocates matching Set or List collections safely")
  public void allocatesMatchingCollections() {
    final Set<Object> sourceSet = new HashSet<>();
    final List<Object> sourceList = List.of(RoadmapUnitTestConstant.SLICE_ITEM_A);
    final Collection<Object> targetSet = JpaAssociationReferenceUtil.allocateMatchingCollection(sourceSet);
    final Collection<Object> targetList =
        JpaAssociationReferenceUtil.allocateMatchingCollection(sourceList);
    assertThat(targetSet).isInstanceOf(LinkedHashSet.class);
    assertThat(targetList).isInstanceOf(ArrayList.class);
  }

  @Test
  @DisplayName("Replaces detached @ManyToOne FK stub with EntityManager.getReference proxy")
  public void resolvesDetachedManyToOneStubViaGetReference() {
    final EntityManager entityManager = mock(EntityManager.class);
    final UUID stubCategoryId = UuidUtil.generateUuidV7();
    final Category stubCategory = Category.builder().id(stubCategoryId).build();
    final Category managedProxy =
        Category.builder()
            .id(stubCategoryId)
            .code(RoadmapUnitTestConstant.SAMPLE_CAT_CODE)
            .version(RoadmapUnitTestConstant.VERSION_1)
            .build();
    when(entityManager.getReference(Category.class, stubCategoryId)).thenReturn(managedProxy);

    final Product payload =
        Product.builder().sku(RoadmapUnitTestConstant.SAMPLE_SKU).category(stubCategory).build();
    JpaAssociationReferenceUtil.resolveSingularEntityReferences(
        entityManager, Product.class, payload);

    verify(entityManager).getReference(Category.class, stubCategoryId);
    assertThat(payload.getCategory()).isSameAs(managedProxy);
  }

  @Test
  @DisplayName("Initializes HibernateProxy references safely inside open transactional session")
  public void initializesHibernateProxyReferenceSafely() {
    final EntityManager entityManager = mock(EntityManager.class);
    final UUID stubCategoryId = UuidUtil.generateUuidV7();
    final Category stubCategory = Category.builder().id(stubCategoryId).build();
    final LazyInitializer lazyInitializer = mock(LazyInitializer.class);
    when(lazyInitializer.isUninitialized()).thenReturn(true);
    final Category hibernateProxy =
        mock(Category.class, withSettings().extraInterfaces(HibernateProxy.class));
    when(((HibernateProxy) hibernateProxy).asHibernateProxy())
        .thenReturn((HibernateProxy) hibernateProxy);
    when(((HibernateProxy) hibernateProxy).getHibernateLazyInitializer())
        .thenReturn(lazyInitializer);
    when(entityManager.getReference(Category.class, stubCategoryId)).thenReturn(hibernateProxy);

    final Product payload =
        Product.builder().sku(RoadmapUnitTestConstant.SAMPLE_SKU).category(stubCategory).build();
    JpaAssociationReferenceUtil.resolveSingularEntityReferences(
        entityManager, Product.class, payload);

    verify(lazyInitializer).initialize();
    assertThat(payload.getCategory()).isSameAs(hibernateProxy);
  }
}
