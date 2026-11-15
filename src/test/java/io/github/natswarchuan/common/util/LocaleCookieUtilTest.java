package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.core.bridge.ReflectiveServletHttpRequest;
import jakarta.servlet.http.Cookie;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Unit tests verifying {@link LocaleCookieUtil} cookie extraction via servlet cookies and headers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class LocaleCookieUtilTest {

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldRejectUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<LocaleCookieUtil> ctor = LocaleCookieUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should extract matching cookie from native servlet Cookie array")
  void shouldExtractFromNativeCookieArray() {
    final MockHttpServletRequest nativeReq = new MockHttpServletRequest();
    nativeReq.setCookies(new Cookie("SESSION", "abc"), new Cookie("NWVMC_LANG", "vi"));
    final DynamicHttpRequest wrapped = new ReflectiveServletHttpRequest(nativeReq);

    assertThat(LocaleCookieUtil.extractCookieValue(wrapped, "NWVMC_LANG")).isEqualTo("vi");
    assertThat(LocaleCookieUtil.extractCookieValue(wrapped, "MISSING")).isNull();
  }

  @Test
  @DisplayName("Should fallback to raw Cookie header when servlet Cookie array is empty")
  void shouldParseRawCookieHeaderFallback() {
    final MockHttpServletRequest nativeReq = new MockHttpServletRequest();
    nativeReq.addHeader("Cookie", "foo=bar; NWVMC_LANG=ja; theme=dark");
    final DynamicHttpRequest wrapped = new ReflectiveServletHttpRequest(nativeReq);

    assertThat(LocaleCookieUtil.extractCookieValue(wrapped, "NWVMC_LANG")).isEqualTo("ja");
    assertThat(LocaleCookieUtil.parseCookieHeader(null, "NWVMC_LANG")).isNull();
    assertThat(LocaleCookieUtil.parseCookieHeader("   ", "NWVMC_LANG")).isNull();
    assertThat(LocaleCookieUtil.extractCookieValue(null, "NWVMC_LANG")).isNull();
  }
}

