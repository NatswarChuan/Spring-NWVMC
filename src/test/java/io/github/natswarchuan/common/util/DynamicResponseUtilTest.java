package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.response.ApiResponse;
import java.lang.reflect.Method;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

/**
 * Unit tests for {@link DynamicResponseUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-25
 */
class DynamicResponseUtilTest {

  @Test
  @DisplayName("Should return existing ResponseEntity without double-wrapping inside ApiResponse")
  public void shouldReturnExistingResponseEntityWithoutDoubleWrapping()
      throws NoSuchMethodException {
    final Method method =
        DynamicResponseUtilTest.class.getMethod("sampleResponseEntityContract");
    final ResponseEntity<ApiResponse<String>> original =
        ResponseEntity.ok()
            .eTag("W/\"abc123\"")
            .body(ApiResponse.success("payload"));

    final Object packaged = DynamicResponseUtil.packageResponse(method, original);

    assertThat(packaged).isSameAs(original);
    assertThat(DynamicResponseUtil.isResponseEntityInstance(original)).isTrue();
    assertThat(DynamicResponseUtil.isResponseEntityInstance(null)).isFalse();
    assertThat(DynamicResponseUtil.isResponseEntityInstance("plain")).isFalse();
  }

  /**
   * Sample contract method used by reflection test.
   *
   * @return response entity contract
   */
  public ResponseEntity<ApiResponse<String>> sampleResponseEntityContract() {
    return ResponseEntity.ok(ApiResponse.success("sample"));
  }
}
