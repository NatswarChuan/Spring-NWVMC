package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link DynamicJpaBatchAndCloneHelper#executeCloneEntity(Class, UUID)} copies
 * superclass fields, resets system/audit/version/state attributes, and uses {@code persist}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class DynamicJpaBatchAndCloneHelperTest {

  @Test
  @DisplayName("executeCloneEntity copies superclass fields, resets audit/version/state, and calls persist")
  public void executeCloneEntity_InheritanceEntity_ResetsAuditAndPersists() {
    final EntityManager entityManager = mock(EntityManager.class);
    final DynamicJpaExecutionHelper jpaExecutionHelper = mock(DynamicJpaExecutionHelper.class);
    final EntityBusinessRuleEngineHelper ruleEngineHelper =
        new EntityBusinessRuleEngineHelper(
            jpaExecutionHelper, new EntityAutoFieldAndStateHelper(null), null);
    final DynamicJpaBatchAndCloneHelper cloneHelper =
        new DynamicJpaBatchAndCloneHelper(entityManager, jpaExecutionHelper, ruleEngineHelper);

    final UUID sourceId = UuidUtil.generateUuidV7();
    final SampleChildCloneEntityFixture source =
        SampleChildCloneEntityFixture.builder()
            .id(sourceId)
            .version(9L)
            .createdBy("original-author")
            .updatedBy("editor")
            .updatedAt(LocalDateTime.of(2026, 1, 1, 9, 0))
            .deleted(Boolean.TRUE)
            .inheritedCategory("HARDWARE")
            .documentCode("CLN-SOURCE99")
            .externalSku("SKU-MAIN")
            .lifecycleState("PUBLISHED")
            .build();
    when(jpaExecutionHelper.findByIdWithEagerRelations(
            SampleChildCloneEntityFixture.class, sourceId))
        .thenReturn(Optional.of(source));

    final SampleChildCloneEntityFixture cloned =
        cloneHelper.executeCloneEntity(SampleChildCloneEntityFixture.class, sourceId);

    verify(entityManager).persist(cloned);
    verify(entityManager).flush();
    assertThat(cloned.getId()).isNotNull();
    assertThat(cloned.getId()).isNotEqualTo(sourceId);
    assertThat(cloned.getVersion()).isNull();
    assertThat(cloned.getCreatedBy()).isNull();
    assertThat(cloned.getUpdatedBy()).isNull();
    assertThat(cloned.getUpdatedAt()).isNull();
    assertThat(cloned.getDeleted()).isFalse();
    assertThat(cloned.getInheritedCategory()).isEqualTo("HARDWARE");
    assertThat(cloned.getDocumentCode()).startsWith("CLN-");
    assertThat(cloned.getDocumentCode()).isNotEqualTo("CLN-SOURCE99");
    assertThat(cloned.getLifecycleState()).isEqualTo("DRAFT");
    assertThat(cloned.getExternalSku())
        .startsWith("SKU-MAIN" + EnterpriseOperationConstant.CLONE_SUFFIX);
  }
}
