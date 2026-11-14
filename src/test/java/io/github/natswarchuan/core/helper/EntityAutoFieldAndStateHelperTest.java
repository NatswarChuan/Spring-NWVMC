package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.exception.custom.BusinessRuleViolationException;
import io.github.natswarchuan.core.annotation.AutoCode;
import io.github.natswarchuan.core.annotation.AutoSlug;
import io.github.natswarchuan.core.annotation.ComputedField;
import io.github.natswarchuan.core.annotation.StateMachine;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link EntityAutoFieldAndStateHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class EntityAutoFieldAndStateHelperTest {

  private EntityAutoFieldAndStateHelper autoFieldAndStateHelper;

  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class SampleEntityWithAutoAnnotations {
    @AutoCode(prefix = "ORD-")
    public String orderCode;

    public String productName;

    @AutoSlug(sourceField = "productName")
    public String slug;

    public String unitPrice;
    public String quantity;

    @ComputedField(operation = "MULTIPLY", sourceFields = {"unitPrice", "quantity"})
    public BigDecimal subTotal;

    @StateMachine(
        initial = "DRAFT",
        transitions = {"DRAFT:SUBMITTED,CANCELLED", "SUBMITTED:APPROVED,REJECTED"},
        deletableStates = {"DRAFT", "CANCELLED"}
    )
    public String status;
  }

  @BeforeEach
  public void setUp() {
    autoFieldAndStateHelper = new EntityAutoFieldAndStateHelper(null);
  }

  @Test
  @DisplayName("applyAutoCodeIfPresent: Automatically generates code with prefix when field is blank")
  public void applyAutoCodeIfPresent_BlankCode_GeneratesPrefixedCode() throws Exception {
    final SampleEntityWithAutoAnnotations entity = new SampleEntityWithAutoAnnotations();
    final Field codeField = SampleEntityWithAutoAnnotations.class.getDeclaredField("orderCode");

    autoFieldAndStateHelper.applyAutoCodeIfPresent(codeField, entity);

    assertThat(entity.getOrderCode()).isNotNull();
    assertThat(entity.getOrderCode()).startsWith("ORD-");
    assertThat(entity.getOrderCode().length()).isEqualTo(12); // "ORD-" (4) + 8 hex chars
  }

  @Test
  @DisplayName("applyAutoCodeIfPresent: Preserves existing code if already populated")
  public void applyAutoCodeIfPresent_ExistingCode_PreservesValue() throws Exception {
    final SampleEntityWithAutoAnnotations entity = SampleEntityWithAutoAnnotations.builder()
        .orderCode("EXISTING-CODE-001")
        .build();
    final Field codeField = SampleEntityWithAutoAnnotations.class.getDeclaredField("orderCode");

    autoFieldAndStateHelper.applyAutoCodeIfPresent(codeField, entity);

    assertThat(entity.getOrderCode()).isEqualTo("EXISTING-CODE-001");
  }

  @Test
  @DisplayName("applyAutoSlugIfPresent: Converts Vietnamese diacritical text into clean URL slug")
  public void applyAutoSlugIfPresent_VietnameseName_GeneratesKebabSlug() throws Exception {
    final SampleEntityWithAutoAnnotations entity = SampleEntityWithAutoAnnotations.builder()
        .productName("Sản phẩm Điện tử Đẹp & Độc Đáo")
        .build();
    final Field slugField = SampleEntityWithAutoAnnotations.class.getDeclaredField("slug");

    autoFieldAndStateHelper.applyAutoSlugIfPresent(SampleEntityWithAutoAnnotations.class, slugField, entity);

    assertThat(entity.getSlug()).isEqualTo("san-pham-dien-tu-dep-doc-dao");
  }

  @Test
  @DisplayName("computeMultiplyFormula: Multiplies numeric string source fields into BigDecimal")
  public void computeMultiplyFormula_ValidNumericStrings_CalculatesProduct() throws Exception {
    final SampleEntityWithAutoAnnotations entity = SampleEntityWithAutoAnnotations.builder()
        .unitPrice("125.50")
        .quantity("4")
        .build();
    final Field subTotalField = SampleEntityWithAutoAnnotations.class.getDeclaredField("subTotal");

    autoFieldAndStateHelper.computeMultiplyFormula(
        subTotalField,
        new String[]{"unitPrice", "quantity"},
        entity
    );

    assertThat(entity.getSubTotal()).isEqualByComparingTo(new BigDecimal("502.00"));
  }

  @Test
  @DisplayName("initializeSingleFieldState: Sets initial state on empty StateMachine field")
  public void initializeSingleFieldState_EmptyStatus_AssignsInitialState() throws Exception {
    final SampleEntityWithAutoAnnotations entity = new SampleEntityWithAutoAnnotations();
    final Field statusField = SampleEntityWithAutoAnnotations.class.getDeclaredField("status");

    autoFieldAndStateHelper.initializeSingleFieldState(statusField, entity);

    assertThat(entity.getStatus()).isEqualTo("DRAFT");
  }

  @Test
  @DisplayName("isTransitionAllowed: Validates permitted and forbidden state transitions")
  public void isTransitionAllowed_RuleMatching_ReturnsExpectedBoolean() {
    final String[] rules = new String[]{
        "DRAFT:SUBMITTED,CANCELLED",
        "SUBMITTED:APPROVED,REJECTED"
    };

    assertThat(autoFieldAndStateHelper.isTransitionAllowed(rules, "DRAFT", "SUBMITTED")).isTrue();
    assertThat(autoFieldAndStateHelper.isTransitionAllowed(rules, "DRAFT", "CANCELLED")).isTrue();
    assertThat(autoFieldAndStateHelper.isTransitionAllowed(rules, "DRAFT", "APPROVED")).isFalse();
    assertThat(autoFieldAndStateHelper.isTransitionAllowed(rules, "SUBMITTED", "APPROVED")).isTrue();
    assertThat(autoFieldAndStateHelper.isTransitionAllowed(rules, "SUBMITTED", "DRAFT")).isFalse();
  }

  @Test
  @DisplayName("verifyFieldTransitionOnEntities: Throws BusinessRuleViolationException on illegal transition")
  public void verifyFieldTransitionOnEntities_IllegalJump_ThrowsException() throws Exception {
    final SampleEntityWithAutoAnnotations existing = SampleEntityWithAutoAnnotations.builder()
        .status("DRAFT")
        .build();
    final SampleEntityWithAutoAnnotations incoming = SampleEntityWithAutoAnnotations.builder()
        .status("APPROVED")
        .build();
    final Field statusField = SampleEntityWithAutoAnnotations.class.getDeclaredField("status");

    assertThatThrownBy(() -> autoFieldAndStateHelper.verifyFieldTransitionOnEntities(statusField, existing, incoming))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  @DisplayName("validateDeletableStateOnField: Validates deletable states and rejects protected states")
  public void validateDeletableStateOnField_StateMachine_RejectsProtectedState() throws Exception {
    final Field statusField = SampleEntityWithAutoAnnotations.class.getDeclaredField("status");

    final SampleEntityWithAutoAnnotations draftEntity = SampleEntityWithAutoAnnotations.builder()
        .status("DRAFT")
        .build();
    autoFieldAndStateHelper.validateDeletableStateOnField(statusField, draftEntity);

    final SampleEntityWithAutoAnnotations submittedEntity = SampleEntityWithAutoAnnotations.builder()
        .status("SUBMITTED")
        .build();
    assertThatThrownBy(() -> autoFieldAndStateHelper.validateDeletableStateOnField(statusField, submittedEntity))
        .isInstanceOf(BusinessRuleViolationException.class);
  }
}

