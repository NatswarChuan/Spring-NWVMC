package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.core.bridge.ReflectiveServletHttpRequest;
import jakarta.servlet.http.Cookie;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Unit tests verifying {@link LocaleResolutionUtil} priority order and subtag matching rules.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class LocaleResolutionUtilTest {

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldRejectUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<LocaleResolutionUtil> ctor =
        LocaleResolutionUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should prioritize lang parameter > X-Language > NWVMC_LANG cookie > Accept-Language")
  void shouldEnforceStrictPriorityOrder() {
    final MockHttpServletRequest req = new MockHttpServletRequest();
    req.addHeader("Accept-Language", "de-DE,en;q=0.8");
    assertThat(LocaleResolutionUtil.resolveDefaultSupportedLocale(new ReflectiveServletHttpRequest(req)).getLanguage())
        .isEqualTo("de");

    req.setCookies(new Cookie("NWVMC_LANG", "ja"));
    assertThat(LocaleResolutionUtil.resolveDefaultSupportedLocale(new ReflectiveServletHttpRequest(req)).getLanguage())
        .isEqualTo("ja");

    req.addHeader("X-Language", "ko-KR");
    assertThat(LocaleResolutionUtil.resolveDefaultSupportedLocale(new ReflectiveServletHttpRequest(req)).getLanguage())
        .isEqualTo("ko");

    req.setParameter("lang", "vi_VN");
    assertThat(LocaleResolutionUtil.resolveDefaultSupportedLocale(new ReflectiveServletHttpRequest(req)).getLanguage())
        .isEqualTo("vi");
  }

  @Test
  @DisplayName("Should handle null request, blank tags, and unsupported languages gracefully")
  void shouldHandleNullAndUnsupportedTags() {
    final Locale fallback = LocaleResolutionUtil.resolveBestMatchLocale(null, I18nContextConstant.DEFAULT_SUPPORTED_LOCALES, "en");
    assertThat(fallback.getLanguage()).isEqualTo("en");

    assertThat(LocaleResolutionUtil.resolveMatchTag("xx-YY", I18nContextConstant.DEFAULT_SUPPORTED_LOCALES))
        .isNull();
    assertThat(LocaleResolutionUtil.resolveMatchTag("   ", I18nContextConstant.DEFAULT_SUPPORTED_LOCALES))
        .isNull();
    assertThat(LocaleResolutionUtil.resolveDefaultLocale("   ").getLanguage()).isEqualTo("en");
  }

  @Test
  @DisplayName("Should reject path traversal, placeholder injection, and oversized tags while caching Locale instances")
  void shouldEnforceI18nSecurityBoundsAndCacheLocale() {
    assertThat(LocaleResolutionUtil.isSafeMessageKey("studio.title")).isTrue();
    assertThat(LocaleResolutionUtil.isSafeMessageKey("../application.yml")).isFalse();
    assertThat(LocaleResolutionUtil.isSafeMessageKey("a/b")).isFalse();
    assertThat(LocaleResolutionUtil.isSafeMessageKey("${java.version}")).isFalse();
    assertThat(LocaleResolutionUtil.isSafeMessageKey("   ")).isFalse();
    assertThat(LocaleResolutionUtil.isSafeMessageKey("k".repeat(129))).isFalse();

    assertThat(LocaleResolutionUtil.resolveMatchTag("en-".repeat(30), I18nContextConstant.DEFAULT_SUPPORTED_LOCALES))
        .isNull();
    assertThat(LocaleResolutionUtil.getOrCacheLocale("vi"))
        .isSameAs(LocaleResolutionUtil.getOrCacheLocale("vi"));
  }
}

