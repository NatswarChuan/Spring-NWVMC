package io.github.natswarchuan.common.constant;

/**
 * Standardized Jakarta Validation message keys, column length constraints, and decimal precision limits.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class ValidationConstant {

  private ValidationConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Validation message key when an entity name field is left blank. */
  public static final String MSG_NAME_NOT_BLANK = "{validation.field.name.not.blank}";

  /** Validation message key when a business code field is left blank. */
  public static final String MSG_CODE_NOT_BLANK = "{validation.field.code.not.blank}";

  /** Validation message key when an email format is invalid. */
  public static final String MSG_EMAIL_INVALID = "{validation.field.email.invalid}";

  /** Validation message key when a numeric value must be positive or zero. */
  public static final String MSG_VALUE_POSITIVE_OR_ZERO = "{validation.field.value.positive}";

  /** Validation message key when a string size exceeds the allowable limit. */
  public static final String MSG_SIZE_EXCEEDED = "{validation.field.size.exceeded}";

  /** Maximum column length of 10 characters (e.g., country ISO codes, currency codes). */
  public static final int LENGTH_10 = 10;

  /** Maximum column length of 30 characters (e.g., status flags, tier levels). */
  public static final int LENGTH_30 = 30;

  /** Maximum column length for business code identifiers (50 characters). */
  public static final int MAX_CODE_LENGTH = 50;

  /** Maximum column length of 60 characters (e.g., order tracking numbers). */
  public static final int LENGTH_60 = 60;

  /** Maximum column length of 80 characters (e.g., country names, provinces). */
  public static final int LENGTH_80 = 80;

  /** Maximum column length of 100 characters (e.g., display tags, pen names). */
  public static final int LENGTH_100 = 100;

  /** Maximum column length for personal names or email addresses (150 characters). */
  public static final int MAX_NAME_LENGTH = 150;

  /** Maximum column length of 200 characters (e.g., company names, product titles). */
  public static final int LENGTH_200 = 200;

  /** Maximum column length of 250 characters (e.g., article headlines, URL paths). */
  public static final int LENGTH_250 = 250;

  /** Maximum column length for description fields (500 characters). */
  public static final int MAX_DESCRIPTION_LENGTH = 500;

  /** Maximum column length for long text or content fields (2000 characters). */
  public static final int LENGTH_2000 = 2000;

  /** Standard decimal precision for financial and monetary calculations (19 digits). */
  public static final int DECIMAL_PRECISION = 19;

  /** Standard decimal scale for financial currency formatting (2 fractional digits). */
  public static final int DECIMAL_SCALE = 2;
}
