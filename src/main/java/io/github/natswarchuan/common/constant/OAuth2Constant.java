package io.github.natswarchuan.common.constant;

/**
 * Constants defining third-party OAuth2 and OpenID Connect (OIDC) Single Sign-On (SSO) integration.
 *
 * <p>Enables declarative authentication with Google, Microsoft Entra ID, GitHub, and generic OIDC providers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class OAuth2Constant {

  private OAuth2Constant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  // Provider Identifiers
  public static final String PROVIDER_GOOGLE = "google";
  public static final String PROVIDER_MICROSOFT = "microsoft";
  public static final String PROVIDER_GITHUB = "github";
  public static final String PROVIDER_OIDC = "oidc";

  // Google OAuth2 & OIDC endpoints
  public static final String GOOGLE_AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
  public static final String GOOGLE_TOKEN_URL = "https://oauth2.googleapis.com/token";
  public static final String GOOGLE_TOKEN_INFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token=";
  public static final String GOOGLE_USER_INFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo";

  // Microsoft Entra ID (Azure AD) endpoints
  public static final String MICROSOFT_AUTH_URL = "https://login.microsoftonline.com/common/oauth2/v2.0/authorize";
  public static final String MICROSOFT_TOKEN_URL = "https://login.microsoftonline.com/common/oauth2/v2.0/token";
  public static final String MICROSOFT_GRAPH_ME_URL = "https://graph.microsoft.com/v1.0/me";

  // GitHub OAuth2 endpoints
  public static final String GITHUB_AUTH_URL = "https://github.com/login/oauth/authorize";
  public static final String GITHUB_TOKEN_URL = "https://github.com/login/oauth/access_token";
  public static final String GITHUB_USER_URL = "https://api.github.com/user";

  // Framework SSO API endpoints
  public static final String PATH_AUTH_SSO_BASE = "/api/v1/auth/sso";
  public static final String PATH_AUTH_SSO_PROVIDER = "/api/v1/auth/sso/{provider}";
  public static final String PATH_AUTH_SSO_AUTHORIZE = "/api/v1/auth/sso/authorize/{provider}";
  public static final String PATH_AUTH_SSO_CALLBACK = "/api/v1/auth/sso/callback/{provider}";

  // OAuth2 query parameters & claims
  public static final String PARAM_CLIENT_ID = "client_id";
  public static final String PARAM_CLIENT_SECRET = "client_secret";
  public static final String PARAM_REDIRECT_URI = "redirect_uri";
  public static final String PARAM_RESPONSE_TYPE = "response_type";
  public static final String PARAM_SCOPE = "scope";
  public static final String PARAM_STATE = "state";
  public static final String PARAM_CODE = "code";
  public static final String PARAM_GRANT_TYPE = "grant_type";

  public static final String GRANT_TYPE_AUTHORIZATION_CODE = "authorization_code";
  public static final String RESPONSE_TYPE_CODE = "code";

  // Standard Scopes
  public static final String SCOPE_OPENID_PROFILE_EMAIL = "openid profile email";
  public static final String SCOPE_MICROSOFT_DEFAULT = "openid profile email User.Read";
  public static final String SCOPE_GITHUB_DEFAULT = "read:user user:email";

  // Standard Claim Keys
  public static final String CLAIM_SUB = "sub";
  public static final String CLAIM_EMAIL = "email";
  public static final String CLAIM_NAME = "name";
  public static final String CLAIM_PICTURE = "picture";
  public static final String CLAIM_AVATAR_URL = "avatar_url";
  public static final String CLAIM_EMAIL_VERIFIED = "email_verified";
  public static final String CLAIM_ID = "id";
  public static final String CLAIM_USER_PRINCIPAL_NAME = "userPrincipalName";
  public static final String CLAIM_DISPLAY_NAME = "displayName";
  public static final String CLAIM_MAIL = "mail";
}

