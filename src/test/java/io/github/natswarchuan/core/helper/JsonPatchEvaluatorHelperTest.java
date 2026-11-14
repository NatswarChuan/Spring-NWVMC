package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link JsonPatchEvaluatorHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class JsonPatchEvaluatorHelperTest {

  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class SamplePatchEntity {
    private String name;
    private String code;
    private BigDecimal price;
    private Integer quantity;
  }

  private JsonPatchEvaluatorHelper helper;

  @BeforeEach
  void setUp() {
    final ObjectMapper objectMapper = new ObjectMapper();
    helper = new JsonPatchEvaluatorHelper(objectMapper);
  }

  @Test
  @DisplayName("applyPatch should return unmodified entity when operations list is null or empty")
  void applyPatch_ReturnsUnmodified_WhenOperationsNullOrEmpty() {
    final SamplePatchEntity entity = SamplePatchEntity.builder().name("Original").build();

    final SamplePatchEntity nullResult = helper.applyPatch(entity, null);
    assertThat(nullResult.getName()).isEqualTo("Original");

    final SamplePatchEntity emptyResult = helper.applyPatch(entity, List.of());
    assertThat(emptyResult.getName()).isEqualTo("Original");
  }

  @Test
  @DisplayName("applyPatch replace should update specified field value")
  void applyPatch_Replace_UpdatesFieldValueSuccessfully() {
    final SamplePatchEntity entity = SamplePatchEntity.builder()
        .name("Old Name")
        .price(new BigDecimal("10.00"))
        .build();

    final List<JsonPatchOperationDto> ops = List.of(
        JsonPatchOperationDto.builder().op(CommonConstant.OP_REPLACE).path("/name").value("New Name").build(),
        JsonPatchOperationDto.builder().op(CommonConstant.OP_REPLACE).path("/price").value("25.50").build()
    );

    helper.applyPatch(entity, ops);

    assertThat(entity.getName()).isEqualTo("New Name");
    assertThat(entity.getPrice()).isEqualByComparingTo("25.50");
  }

  @Test
  @DisplayName("applyPatch test should succeed when field value matches precondition")
  void applyPatch_Test_SucceedsWhenPreconditionMatches() {
    final SamplePatchEntity entity = SamplePatchEntity.builder()
        .code("PRD-001")
        .price(new BigDecimal("100.00"))
        .build();

    final List<JsonPatchOperationDto> ops = List.of(
        JsonPatchOperationDto.builder().op(CommonConstant.OP_TEST).path("/code").value("PRD-001").build(),
        JsonPatchOperationDto.builder().op(CommonConstant.OP_REPLACE).path("/price").value("120.00").build()
    );

    helper.applyPatch(entity, ops);

    assertThat(entity.getPrice()).isEqualByComparingTo("120.00");
  }

  @Test
  @DisplayName("applyPatch test should throw PRECONDITION_FAILED when value does not match")
  void applyPatch_Test_ThrowsPreconditionFailed_WhenPreconditionDiffers() {
    final SamplePatchEntity entity = SamplePatchEntity.builder()
        .code("PRD-001")
        .build();

    final List<JsonPatchOperationDto> ops = List.of(
        JsonPatchOperationDto.builder().op(CommonConstant.OP_TEST).path("/code").value("PRD-MISMATCH").build()
    );

    assertThatThrownBy(() -> helper.applyPatch(entity, ops))
        .isInstanceOf(BaseBusinessException.class)
        .matches(ex -> ((BaseBusinessException) ex).getHttpStatus() == io.github.natswarchuan.common.constant.StandardHttpStatus.PRECONDITION_FAILED);
  }

  @Test
  @DisplayName("applyPatch copy should copy value from source field to destination field")
  void applyPatch_Copy_CopiesValueAcrossFields() {
    final SamplePatchEntity entity = SamplePatchEntity.builder()
        .code("ORIGINAL-CODE")
        .name("Placeholder")
        .build();

    final List<JsonPatchOperationDto> ops = List.of(
        JsonPatchOperationDto.builder().op(CommonConstant.OP_COPY).from("/code").path("/name").build()
    );

    helper.applyPatch(entity, ops);

    assertThat(entity.getName()).isEqualTo("ORIGINAL-CODE");
    assertThat(entity.getCode()).isEqualTo("ORIGINAL-CODE");
  }

  @Test
  @DisplayName("applyPatch move should move value and set source field to null")
  void applyPatch_Move_MovesValueAndNullsSource() {
    final SamplePatchEntity entity = SamplePatchEntity.builder()
        .code("MOVE-ME")
        .name("Old")
        .build();

    final List<JsonPatchOperationDto> ops = List.of(
        JsonPatchOperationDto.builder().op(CommonConstant.OP_MOVE).from("/code").path("/name").build()
    );

    helper.applyPatch(entity, ops);

    assertThat(entity.getName()).isEqualTo("MOVE-ME");
    assertThat(entity.getCode()).isNull();
  }

  @Test
  @DisplayName("applyPatch remove should set target field value to null")
  void applyPatch_Remove_NullsTargetField() {
    final SamplePatchEntity entity = SamplePatchEntity.builder()
        .name("To Be Removed")
        .build();

    final List<JsonPatchOperationDto> ops = List.of(
        JsonPatchOperationDto.builder().op(CommonConstant.OP_REMOVE).path("/name").build()
    );

    helper.applyPatch(entity, ops);

    assertThat(entity.getName()).isNull();
  }
}

