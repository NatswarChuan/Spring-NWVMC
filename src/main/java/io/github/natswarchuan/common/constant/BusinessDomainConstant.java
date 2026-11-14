package io.github.natswarchuan.common.constant;

/**
 * Business domain rule constants (Domain Prefixes, State Machine States &amp; Rules, Field Names)
 * used by declarative annotations on Entities and Controllers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class BusinessDomainConstant {

  private BusinessDomainConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Auto-generated code prefix for Orders. */
  public static final String PREFIX_ORDER_CODE = "ORD-";

  /** Auto-generated code prefix for Employees. */
  public static final String PREFIX_EMPLOYEE_CODE = "EMP-";

  /** Newly created order state awaiting processing. */
  public static final String STATE_PENDING = "PENDING";

  /** Confirmed order state. */
  public static final String STATE_CONFIRMED = "CONFIRMED";

  /** Paid order state. */
  public static final String STATE_PAID = "PAID";

  /** Shipping order state. */
  public static final String STATE_SHIPPED = "SHIPPED";

  /** Successfully delivered order state. */
  public static final String STATE_DELIVERED = "DELIVERED";

  /** Cancelled order state. */
  public static final String STATE_CANCELLED = "CANCELLED";

  /** Refunded order state. */
  public static final String STATE_REFUNDED = "REFUNDED";

  /** Transition rule from PENDING to CONFIRMED or CANCELLED. */
  public static final String RULE_PENDING_TO_NEXT = "PENDING:CONFIRMED,CANCELLED";

  /** Transition rule from CONFIRMED to PAID or CANCELLED. */
  public static final String RULE_CONFIRMED_TO_NEXT = "CONFIRMED:PAID,CANCELLED";

  /** Transition rule from PAID to SHIPPED or REFUNDED. */
  public static final String RULE_PAID_TO_NEXT = "PAID:SHIPPED,REFUNDED";

  /** Transition rule from SHIPPED to DELIVERED. */
  public static final String RULE_SHIPPED_TO_NEXT = "SHIPPED:DELIVERED";

  /** Employee probation status. */
  public static final String STATUS_PROBATION = "PROBATION";

  /** Senior employee status after promotion. */
  public static final String STATUS_SENIOR_ACTIVE = "SENIOR_ACTIVE";

  /** Executive employee status. */
  public static final String STATUS_EXECUTIVE = "EXECUTIVE";

  /** Article title property name used as the source for AutoSlug. */
  public static final String FIELD_TITLE = "title";

  /** Employee salary property name. */
  public static final String FIELD_SALARY = "salary";

  /** Employee employment status property name. */
  public static final String FIELD_EMPLOYMENT_STATUS = "employmentStatus";

  /** Order status property name. */
  public static final String FIELD_ORDER_STATUS = "orderStatus";

  /** Order total amount property name. */
  public static final String FIELD_TOTAL_AMOUNT = "totalAmount";

  /** Article view count property name. */
  public static final String FIELD_VIEW_COUNT = "viewCount";

  /** Department annual budget property name. */
  public static final String FIELD_ANNUAL_BUDGET = "annualBudget";
}
