package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.I18nConstant;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties container for framework internationalization (i18n).
 *
 * <p>Enables declarative customization of default locale, supported locales list,
 * and header resolution strategies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
public class I18nLocalizationProperties {

  /**
   * Default language tag used when no Accept-Language or X-Language header is present in request.
   * Defaults to "en" (English).
   */
  private String defaultLocale = I18nConstant.DEFAULT_LOCALE_TAG;

  /**
   * List of supported language tags for the application.
   * By default, includes the top 20 most spoken languages in the world.
   */
  private List<String> supportedLocales = List.of(
      I18nConstant.LANG_EN,
      I18nConstant.LANG_ZH,
      I18nConstant.LANG_HI,
      I18nConstant.LANG_ES,
      I18nConstant.LANG_FR,
      I18nConstant.LANG_AR,
      I18nConstant.LANG_BN,
      I18nConstant.LANG_PT,
      I18nConstant.LANG_RU,
      I18nConstant.LANG_UR,
      I18nConstant.LANG_ID,
      I18nConstant.LANG_DE,
      I18nConstant.LANG_JA,
      I18nConstant.LANG_VI,
      I18nConstant.LANG_KO,
      I18nConstant.LANG_TR,
      I18nConstant.LANG_IT,
      I18nConstant.LANG_TH,
      I18nConstant.LANG_FA,
      I18nConstant.LANG_PL
  );

  /**
   * Cache duration in seconds for message bundles.
   */
  private int cacheSeconds = I18nConstant.MESSAGE_CACHE_SECONDS;
}

