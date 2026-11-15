package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.Objects;

/**
 * Utility providing specialized cryptographic and partial masking algorithms for PII data.
 *
 * <p>Protects emails, phone numbers, credit card tokens, and government IDs from exposure
 * in logs, REST API payloads, and frontend displays.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class PiiDataMaskingUtil {

  private PiiDataMaskingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Partially masks an email address preserving first character and domain (e.g. {@code j***@domain.com}).
   *
   * @param email raw email string
   * @return masked email string
   */
  public static String maskEmail(final String email) {
    if (Objects.isNull(email)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String clean = email.trim();
    final int atIndex = clean.indexOf('@');
    if (atIndex <= 1) {
      return CommonConstant.STR_SYMBOL;
    }
    final String prefix = clean.substring(0, 1);
    final String domain = clean.substring(atIndex);
    return prefix + CommonConstant.STR_SYMBOL_2 + domain;
  }

  /**
   * Partially masks a phone number preserving the prefix and last 3 digits.
   *
   * @param phone raw phone number string
   * @return masked phone number string
   */
  public static String maskPhoneNumber(final String phone) {
    if (Objects.isNull(phone)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String clean = phone.trim();
    if (clean.length() < 6) {
      return CommonConstant.STR_SYMBOL_3;
    }
    final String suffix = clean.substring(clean.length() - 3);
    return CommonConstant.STR_SYMBOL_4 + suffix;
  }

  /**
   * Masks a credit card or bank account number preserving only the final 4 digits.
   *
   * @param cardNumber raw card number string
   * @return masked card representation (e.g. {@code ****-****-****-1234})
   */
  public static String maskCreditCard(final String cardNumber) {
    if (Objects.isNull(cardNumber)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String clean = cardNumber.replaceAll(CommonConstant.STR_0_9, CommonConstant.EMPTY_STRING);
    if (clean.length() < 4) {
      return CommonConstant.STR_SYMBOL_5;
    }
    final String lastFour = clean.substring(clean.length() - 4);
    return CommonConstant.STR_SYMBOL_6 + lastFour;
  }

  /**
   * Fully masks a national identity or social security number with fixed asterisk pattern.
   *
   * @param idNumber raw government ID number
   * @return redacted string representation
   */
  public static String maskNationalId(final String idNumber) {
    if (Objects.isNull(idNumber)) {
      return CommonConstant.EMPTY_STRING;
    }
    return CommonConstant.STR_SYMBOL_7;
  }
}

