package io.github.natswarchuan.config;


import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.resolver.HeaderLocaleResolver;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.exception.InvalidConfigurationException;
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
      final Class<?> sourceClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_RELOADABLE_MESSAGE_SOURCE);
      final Object source =
          ReflectionMetadataCacheUtil.resolveConstructor(sourceClass).newInstance();
      ReflectionMetadataCacheUtil.resolveMethod(
              sourceClass, CommonConstant.STR_SET_BASENAME, String.class)
          .invoke(source, I18nConstant.MESSAGE_BUNDLE_BASENAME);
      ReflectionMetadataCacheUtil.resolveMethod(
              sourceClass, CommonConstant.STR_SET_DEFAULT_ENCODING, String.class)
          .invoke(source, StandardCharsets.UTF_8.name());
      ReflectionMetadataCacheUtil.resolveMethod(
              sourceClass, CommonConstant.STR_SET_CACHE_SECONDS, int.class)
          .invoke(source, cacheSecs);
      ReflectionMetadataCacheUtil.resolveMethod(
              sourceClass, CommonConstant.STR_SET_USE_CODE_AS_DEFAULT_MESSAGE, boolean.class)
          .invoke(source, true);
      ReflectionMetadataCacheUtil.resolveMethod(
              sourceClass, CommonConstant.STR_SET_FALLBACK_TO_SYSTEM_LOCALE, boolean.class)
          .invoke(source, false);
      return source;
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_REFLECTIVE_RELOADABLE_RESOURCE_BUNDL, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, ex.getMessage());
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
