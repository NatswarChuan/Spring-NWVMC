package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.CommonConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for a single OAuth2 / OIDC Single Sign-On provider.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
public class OAuth2ProviderProperties {

  private String clientId = CommonConstant.EMPTY_STRING;
  private String clientSecret = CommonConstant.EMPTY_STRING;
  private String redirectUri = CommonConstant.EMPTY_STRING;
  private String authorizationUri = CommonConstant.EMPTY_STRING;
  private String tokenUri = CommonConstant.EMPTY_STRING;
  private String userInfoUri = CommonConstant.EMPTY_STRING;
  private String scope = CommonConstant.EMPTY_STRING;
}

