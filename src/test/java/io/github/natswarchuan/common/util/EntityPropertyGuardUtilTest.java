package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying mass-assignment protection and primitive default preservation in {@link
 * EntityBeanMergeUtil} and {@link EntityPropertyGuardUtil}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class EntityPropertyGuardUtilTest {

  @Test
  @DisplayName("mergeNonNullProperties blocks audit, custom tenant/owner, version, AutoCode, and ComputedField")
  public void mergeNonNullProperties_ProtectedFields_AreNotOverwritten() {
    final UUID originalId = UuidUtil.generateUuidV7();
    final SampleProtectedEntityFixture existing =
        SampleProtectedEntityFixture.builder()
            .id(originalId)
            .version(5L)
            .orgId("tenant-a")
            .ownerAccount("alice")
            .createdBy("alice")
            .updatedBy("alice")
            .updatedAt(LocalDateTime.of(2026, 1, 1, 10, 0))
            .code("PRM-11112222")
            .computedTotal(new BigDecimal("99.00"))
            .title("Original Title")
            .primitiveStock(42)
            .primitiveEnabled(true)
            .boxedStock(15)
            .boxedEnabled(Boolean.TRUE)
            .build();

    final SampleProtectedEntityFixture patchPayload =
        SampleProtectedEntityFixture.builder()
            .id(UuidUtil.generateUuidV7())
            .orgId("tenant-attacker")
            .ownerAccount("mallory")
            .createdBy("mallory")
            .updatedBy("mallory")
            .updatedAt(LocalDateTime.of(2030, 12, 31, 23, 59))
            .code("SPOOF-999")
            .computedTotal(new BigDecimal("0.01"))
            .title("Patched Title")
            .primitiveStock(0)
            .primitiveEnabled(false)
            .boxedStock(0)
            .boxedEnabled(Boolean.FALSE)
            .build();

    EntityBeanMergeUtil.mergeNonNullProperties(patchPayload, existing);

    assertThat(existing.getId()).isEqualTo(originalId);
    assertThat(existing.getOrgId()).isEqualTo("tenant-a");
    assertThat(existing.getOwnerAccount()).isEqualTo("alice");
    assertThat(existing.getCreatedBy()).isEqualTo("alice");
    assertThat(existing.getUpdatedBy()).isEqualTo("alice");
    assertThat(existing.getUpdatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 1, 10, 0));
    assertThat(existing.getCode()).isEqualTo("PRM-11112222");
    assertThat(existing.getComputedTotal()).isEqualByComparingTo(new BigDecimal("99.00"));
    assertThat(existing.getTitle()).isEqualTo("Patched Title");
    assertThat(existing.getPrimitiveStock()).isEqualTo(42);
    assertThat(existing.isPrimitiveEnabled()).isTrue();
    assertThat(existing.getBoxedStock()).isZero();
    assertThat(existing.getBoxedEnabled()).isFalse();
  }
}
