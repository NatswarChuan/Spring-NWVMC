package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OAuth2Constant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties container for third-party Single Sign-On (Google, Microsoft, GitHub, OIDC).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 * @deprecated Unused legacy OAuth2 SSO property container retained for {@code 0.1.x} binary
 *     compatibility only; scheduled for removal in {@code 0.2.0}.
 */
@Deprecated(since = "0.1.4", forRemoval = true)
@SuppressWarnings(CommonConstant.SUPPRESS_REMOVAL)
@Getter
@Setter
public class OAuth2SecurityProperties {

  /**
   * Master toggle for third-party OAuth2 SSO integration.
   */
  private boolean enabled = true;

  /**
   * Google OAuth2 / OpenID Connect SSO settings.
   */
  private OAuth2ProviderProperties google = createDefaultGoogleProvider();

  /**
   * Microsoft Entra ID (Azure AD) SSO settings.
   */
  private OAuth2ProviderProperties microsoft = createDefaultMicrosoftProvider();

  /**
   * GitHub OAuth2 SSO settings.
   */
  private OAuth2ProviderProperties github = createDefaultGithubProvider();

  /**
   * Generic OpenID Connect provider settings.
   */
  private OAuth2ProviderProperties oidc = new OAuth2ProviderProperties();

  public OAuth2ProviderProperties createDefaultGoogleProvider() {
    final OAuth2ProviderProperties provider = new OAuth2ProviderProperties();
    provider.setAuthorizationUri(OAuth2Constant.GOOGLE_AUTH_URL);
    provider.setTokenUri(OAuth2Constant.GOOGLE_TOKEN_URL);
    provider.setUserInfoUri(OAuth2Constant.GOOGLE_USER_INFO_URL);
    provider.setScope(OAuth2Constant.SCOPE_OPENID_PROFILE_EMAIL);
    return provider;
  }

  public OAuth2ProviderProperties createDefaultMicrosoftProvider() {
    final OAuth2ProviderProperties provider = new OAuth2ProviderProperties();
    provider.setAuthorizationUri(OAuth2Constant.MICROSOFT_AUTH_URL);
    provider.setTokenUri(OAuth2Constant.MICROSOFT_TOKEN_URL);
    provider.setUserInfoUri(OAuth2Constant.MICROSOFT_GRAPH_ME_URL);
    provider.setScope(OAuth2Constant.SCOPE_MICROSOFT_DEFAULT);
    return provider;
  }

  public OAuth2ProviderProperties createDefaultGithubProvider() {
    final OAuth2ProviderProperties provider = new OAuth2ProviderProperties();
    provider.setAuthorizationUri(OAuth2Constant.GITHUB_AUTH_URL);
    provider.setTokenUri(OAuth2Constant.GITHUB_TOKEN_URL);
    provider.setUserInfoUri(OAuth2Constant.GITHUB_USER_URL);
    provider.setScope(OAuth2Constant.SCOPE_GITHUB_DEFAULT);
    return provider;
  }
}

