package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link UuidUtil}.
 *
 * @author NatswarChuan
 */
public class UuidUtilTest {

  @Test
  @DisplayName("generateUuidV7: generates valid version 7 UUID instance")
  public void generateUuidV7_ValidCall_ReturnsVersion7Uuid() {
    final UUID uuid = UuidUtil.generateUuidV7();
    assertThat(uuid).isNotNull();
    assertThat(uuid.version()).isEqualTo(TestConstant.EXPECTED_UUID_VERSION_7);
  }

  @Test
  @DisplayName("generateUuidV7String: generates valid UUIDv7 string passing regex validation")
  public void generateUuidV7String_ValidCall_ReturnsValidUuidString() {
    final String uuidStr = UuidUtil.generateUuidV7String();
    assertThat(uuidStr).isNotBlank();
    assertThat(UuidUtil.isValidUuid(uuidStr)).isTrue();
  }

  @Test
  @DisplayName("isValidUuid: returns false when input is null, empty, or malformed")
  public void isValidUuid_InvalidInputs_ReturnsFalse() {
    assertThat(UuidUtil.isValidUuid(null)).isFalse();
    assertThat(UuidUtil.isValidUuid(CommonConstant.EMPTY_STRING)).isFalse();
    assertThat(UuidUtil.isValidUuid(TestConstant.BLANK_SPACES)).isFalse();
    assertThat(UuidUtil.isValidUuid(TestConstant.INVALID_UUID_TEXT)).isFalse();
  }
}
