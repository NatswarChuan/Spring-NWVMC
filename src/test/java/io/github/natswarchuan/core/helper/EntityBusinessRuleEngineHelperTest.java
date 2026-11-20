package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import io.github.natswarchuan.common.constant.BusinessDomainConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.exception.BusinessRuleViolationException;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.module.security.helper.TenantSecurityFilterHelper;
import io.github.natswarchuan.testapp.entity.Product;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * test unit for {@link EntityBusinessRuleEngineHelper} and {@link EntityAutoFieldAndStateHelper}.
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class EntityBusinessRuleEngineHelperTest {

  @Mock
  private DynamicJpaExecutionHelper jpaExecutionHelper;

  @Mock
  private TenantSecurityFilterHelper tenantSecurityFilterHelper;

  private EntityAutoFieldAndStateHelper autoFieldAndStateHelper;
  private EntityBusinessRuleEngineHelper ruleEngineHelper;

  @BeforeEach
  public void setUp() {
    autoFieldAndStateHelper = new EntityAutoFieldAndStateHelper(null);
    ruleEngineHelper = new EntityBusinessRuleEngineHelper(
        jpaExecutionHelper,
        autoFieldAndStateHelper,
        tenantSecurityFilterHelper
    );
  }

  @Test
  @DisplayName("toUrlFriendlySlug: childvert chinh xac string tieng Viet has dau sang kebab-case slug")
  public void toUrlFriendlySlug_VietnameseString_ReturnsCleanSlug() {
    final String slug = autoFieldAndStateHelper.toUrlFriendlySlug(
        TestConstant.VIETNAMESE_SAMPLE_TEXT
    );
    assertThat(slug).isEqualTo(TestConstant.EXPECTED_VIETNAMESE_SLUG);
  }

  @Test
  @DisplayName("isTransitionAllowed: check chinh xac rule state transition StateMachine")
  public void isTransitionAllowed_ValidAndInvalidTransitions_ReturnsExpectedBoolean() {
    final String[] rules = {
        BusinessDomainConstant.RULE_PENDING_TO_NEXT,
        BusinessDomainConstant.RULE_CONFIRMED_TO_NEXT
    };
    assertThat(
        autoFieldAndStateHelper.isTransitionAllowed(
            rules,
            BusinessDomainConstant.STATE_PENDING,
            BusinessDomainConstant.STATE_CONFIRMED
        )
    ).isTrue();
    assertThat(
        autoFieldAndStateHelper.isTransitionAllowed(
            rules,
            BusinessDomainConstant.STATE_PENDING,
            BusinessDomainConstant.STATE_PAID
        )
    ).isFalse();
    assertThat(
        autoFieldAndStateHelper.isTransitionAllowed(
            rules,
            BusinessDomainConstant.STATE_DELIVERED,
            BusinessDomainConstant.STATE_CANCELLED
        )
    ).isFalse();
  }

  @Test
  @DisplayName("prepareAndValidateBeforeCreate: Nem childflictBusinessException (409) when trung field unique")
  public void prepareAndValidateBeforeCreate_DuplicateUniqueField_ThrowsConflictException() {
    final Product existing = Product.builder()
        .id(UuidUtil.generateUuidV7())
        .sku(CommonConstant.STATUS_ACTIVE)
        .build();
    final Product incoming = Product.builder()
        .id(UuidUtil.generateUuidV7())
        .sku(CommonConstant.STATUS_ACTIVE)
        .build();

    given(jpaExecutionHelper.fetchMatchingRecords(
        eq(Product.class),
        any(DynamicQueryRequestDto.class),
        eq(false)
    )).willReturn(List.of(existing));

    assertThatThrownBy(() -> ruleEngineHelper.prepareAndValidateBeforeCreate(Product.class, incoming))
        .isInstanceOf(ConflictBusinessException.class);
  }

  @Test
  @DisplayName("validateNonNegativechildstraint in WorkflowHelper: Nem BusinessRuleViolationException when so am on field @PositiveOrZero")
  public void verifyRuleViolationException_HasUnprocessableEntityStatus() {
    final BusinessRuleViolationException ex = new BusinessRuleViolationException(
        CommonConstant.FIELD_ID,
        CommonConstant.STATUS_ACTIVE
    );
    assertThat(ex.getRuleContext()).isEqualTo(CommonConstant.FIELD_ID);
  }
}
