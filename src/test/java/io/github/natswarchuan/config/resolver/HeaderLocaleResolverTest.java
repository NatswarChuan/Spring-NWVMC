package io.github.natswarchuan.config.resolver;

import jakarta.servlet.http.Cookie;

import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests verifying HeaderLocaleResolver priority and matching across top 20 global languages.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class HeaderLocaleResolverTest {

  @Test
  @DisplayName("Should resolve locale from X-Language custom header with highest priority")
  void testResolveFromCustomLanguageHeader() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final HeaderLocaleResolver resolver = new HeaderLocaleResolver(properties);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpHeaderConstant.HEADER_CUSTOM_LANGUAGE, "vi");
    request.addHeader(HttpHeaderConstant.HEADER_ACCEPT_LANGUAGE, "en-US,en;q=0.9");

    final Locale resolved = resolver.resolveLocale(request);
    assertThat(resolved.getLanguage()).isEqualTo("vi");
  }

  @Test
  @DisplayName("Should fallback to Accept-Language standard header when X-Language is not present")
  void testResolveFromAcceptLanguageHeader() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final HeaderLocaleResolver resolver = new HeaderLocaleResolver(properties);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpHeaderConstant.HEADER_ACCEPT_LANGUAGE, "fr-FR,fr;q=0.9,en;q=0.8");

    final Locale resolved = resolver.resolveLocale(request);
    assertThat(resolved.getLanguage()).isEqualTo("fr");
  }

  @Test
  @DisplayName("Should fallback to configured default locale when no language header matches")
  void testFallbackToConfiguredDefaultLocale() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    properties.getI18n().setDefaultLocale("es");
    final HeaderLocaleResolver resolver = new HeaderLocaleResolver(properties);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    final Locale resolved = resolver.resolveLocale(request);
    assertThat(resolved.getLanguage()).isEqualTo("es");
  }

  @Test
  @DisplayName("Should match top 20 global languages correctly")
  void testMatchTop20Languages() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final HeaderLocaleResolver resolver = new HeaderLocaleResolver(properties);

    final String[] tags = {"en", "zh", "hi", "es", "fr", "ar", "bn", "pt", "ru", "ur", "id", "de", "ja", "vi", "ko", "tr", "it", "th", "fa", "pl"};
    for (final String tag : tags) {
      final Locale matched = resolver.matchSupportedLocale(tag);
      assertThat(matched).as("Language tag %s must be supported", tag).isNotNull();
      assertThat(matched.getLanguage()).isEqualTo(tag);
    }
  }

  @Test
  @DisplayName("Should prioritize lang query parameter and NWVMC_LANG cookie before Accept-Language")
  void testQueryParamAndCookiePriority() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final HeaderLocaleResolver resolver = new HeaderLocaleResolver(properties);

    final MockHttpServletRequest cookieReq = new MockHttpServletRequest();
    cookieReq.addHeader("Accept-Language", "fr-FR");
    cookieReq.setCookies(new Cookie("NWVMC_LANG", "ja"));
    assertThat(resolver.resolveLocale(cookieReq).getLanguage()).isEqualTo("ja");

    cookieReq.addHeader("X-Language", "vi");
    assertThat(resolver.resolveLocale(cookieReq).getLanguage()).isEqualTo("vi");

    cookieReq.setParameter("lang", "tr");
    assertThat(resolver.resolveLocale(cookieReq).getLanguage()).isEqualTo("tr");
  }
}

