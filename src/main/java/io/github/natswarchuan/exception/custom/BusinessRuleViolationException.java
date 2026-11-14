package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when a domain business rule or state machine transition is violated (HTTP 422 Unprocessable Entity).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
public class BusinessRuleViolationException extends BaseBusinessException {

  private final String ruleContext;

  /**
   * Initializes a new business rule violation exception.
   *
   * @param ruleContext context or target field where the violation occurred
   * @param detailMessage detailed description of the violated business rule
   */
  public BusinessRuleViolationException(final String ruleContext, final String detailMessage) {
    super(
        StandardHttpStatus.UNPROCESSABLE_ENTITY,
        ErrorConstant.ERR_BUSINESS_RULE_VIOLATION,
        List.of(ruleContext, detailMessage)
    );
    this.ruleContext = ruleContext;
  }
}
