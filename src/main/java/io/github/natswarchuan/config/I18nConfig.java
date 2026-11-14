package io.github.natswarchuan.config;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.resolver.HeaderLocaleResolver;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise configuration supporting standard internationalization (i18n) based on HTTP Headers
 * {@code Accept-Language} and {@code X-Language}.
 *
 * <p>Supports the top 20 most spoken languages in the world with configurable default locale
 * and zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoConfigurationBean
@RequiredArgsConstructor
public class I18nConfig {

  private final ControllerToApiProperties frameworkProperties;

  /**
   * Initializes the header-based locale resolver evaluating {@code X-Language} and {@code Accept-Language}.
   *
   * @return LocaleResolver proxy supporting top 20 global languages with configurable default locale
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_LOCALE_RESOLVER)
  public Object localeResolver() {
    return HeaderLocaleResolver.createProxy(new HeaderLocaleResolver(frameworkProperties));
  }

  /**
   * Initializes multilingual UTF-8 MessageSource with configurable caching reflectively.
   *
   * @return MessageSource instance for localized messages and validation
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_MESSAGE_SOURCE)
  public Object messageSource() {
    int cacheSecs = resolveCacheSeconds();
    try {
      final Class<?> sourceClass = Class.forName(BridgeConstant.CLASS_RELOADABLE_MESSAGE_SOURCE);
      final Object source = sourceClass.getDeclaredConstructor().newInstance();
      sourceClass.getMethod("setBasename", String.class)
          .invoke(source, I18nConstant.MESSAGE_BUNDLE_BASENAME);
      sourceClass.getMethod("setDefaultEncoding", String.class)
          .invoke(source, StandardCharsets.UTF_8.name());
      sourceClass.getMethod("setCacheSeconds", int.class)
          .invoke(source, cacheSecs);
      sourceClass.getMethod("setUseCodeAsDefaultMessage", boolean.class)
          .invoke(source, true);
      return source;
    } catch (final Exception ex) {
      log.debug("Reflective ReloadableResourceBundleMessageSource fallback: {}", ex.getMessage());
      return new Object();
    }
  }

  /**
   * Resolves configured message bundle cache duration in seconds.
   *
   * @return cache seconds integer
   */
  public int resolveCacheSeconds() {
    if (Objects.isNull(frameworkProperties)) {
      return I18nConstant.MESSAGE_CACHE_SECONDS;
    }
    if (Objects.isNull(frameworkProperties.getI18n())) {
      return I18nConstant.MESSAGE_CACHE_SECONDS;
    }
    return frameworkProperties.getI18n().getCacheSeconds();
  }
}
