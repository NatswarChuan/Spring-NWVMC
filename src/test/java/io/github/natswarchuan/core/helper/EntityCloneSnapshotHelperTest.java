package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link EntityCloneSnapshotHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class EntityCloneSnapshotHelperTest {

  private EntityCloneSnapshotHelper cloneHelper;

  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class SampleCloneableEntity {
    public String id;
    public String title;
    public Integer counter;
    public Boolean active;
  }

  @BeforeEach
  public void setUp() {
    cloneHelper = new EntityCloneSnapshotHelper();
  }

  @Test
  @DisplayName("createDetachedShallowCopy: Returns null when source is null")
  public void createDetachedShallowCopy_NullSource_ReturnsNull() {
    final SampleCloneableEntity copy = cloneHelper.createDetachedShallowCopy(null);
    assertThat(copy).isNull();
  }

  @Test
  @DisplayName("createDetachedShallowCopy: Duplicates all fields into distinct object instance")
  public void createDetachedShallowCopy_ValidObject_DuplicatesStateDistinctReference() {
    final SampleCloneableEntity original = SampleCloneableEntity.builder()
        .id("UUID-ORIG-01")
        .title("Original Title")
        .counter(42)
        .active(true)
        .build();

    final SampleCloneableEntity copy = cloneHelper.createDetachedShallowCopy(original);

    assertThat(copy).isNotNull();
    assertThat(copy).isNotSameAs(original);
    assertThat(copy.getId()).isEqualTo("UUID-ORIG-01");
    assertThat(copy.getTitle()).isEqualTo("Original Title");
    assertThat(copy.getCounter()).isEqualTo(42);
    assertThat(copy.getActive()).isTrue();

    // Verify mutations on copy do not affect original
    copy.setTitle("Modified in Copy");
    assertThat(original.getTitle()).isEqualTo("Original Title");
  }

  @Test
  @DisplayName("instantiateEmptyInstance: Instantiates new object instance with default constructor")
  public void instantiateEmptyInstance_ValidClass_ReturnsNewInstance() {
    final SampleCloneableEntity instance = cloneHelper.instantiateEmptyInstance(SampleCloneableEntity.class);
    assertThat(instance).isNotNull();
    assertThat(instance.getId()).isNull();
  }
}

