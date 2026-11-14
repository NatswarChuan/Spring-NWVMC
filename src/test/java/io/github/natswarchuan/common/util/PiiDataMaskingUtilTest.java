package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying PII data masking algorithms for emails, phones, credit cards and IDs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class PiiDataMaskingUtilTest {

  @Test
  @DisplayName("maskEmail should partially mask email preserving first letter and domain")
  public void testMaskEmail() {
    assertThat(PiiDataMaskingUtil.maskEmail(null)).isEmpty();
    assertThat(PiiDataMaskingUtil.maskEmail("a@b.com")).isEqualTo("***@***");
    assertThat(PiiDataMaskingUtil.maskEmail("john.doe@company.org")).isEqualTo("j***@company.org");
  }

  @Test
  @DisplayName("maskPhoneNumber should mask phone numbers preserving last 3 digits")
  public void testMaskPhoneNumber() {
    assertThat(PiiDataMaskingUtil.maskPhoneNumber(null)).isEmpty();
    assertThat(PiiDataMaskingUtil.maskPhoneNumber("123")).isEqualTo("******");
    assertThat(PiiDataMaskingUtil.maskPhoneNumber("+84-987-654-321")).isEqualTo("***-***-321");
  }

  @Test
  @DisplayName("maskCreditCard should mask all digits except the last 4")
  public void testMaskCreditCard() {
    assertThat(PiiDataMaskingUtil.maskCreditCard(null)).isEmpty();
    assertThat(PiiDataMaskingUtil.maskCreditCard("12")).isEqualTo("****-****-****-****");
    assertThat(PiiDataMaskingUtil.maskCreditCard("4111-2222-3333-4444")).isEqualTo("****-****-****-4444");
  }

  @Test
  @DisplayName("maskNationalId should redact full national identification numbers")
  public void testMaskNationalId() {
    assertThat(PiiDataMaskingUtil.maskNationalId(null)).isEmpty();
    assertThat(PiiDataMaskingUtil.maskNationalId("001200001234")).isEqualTo("************");
  }
}

