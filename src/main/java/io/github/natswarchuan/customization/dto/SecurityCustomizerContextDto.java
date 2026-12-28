package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Strongly-typed context for Group 3: Security &amp; Identity Customization.
 *
 * <p>Covers Spring Security, Spring Authorization Server, and Spring CredHub.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Security and Identity Customization Context")
public class SecurityCustomizerContextDto {

  @Schema(description = "OAuth2 / OIDC token issuer URI", example = "https://auth.enterprise.com")
  private String issuerUri;

  @Schema(description = "JWK Set URI for signature verification", example = "https://auth.enterprise.com/oauth2/jwks")
  private String jwkSetUri;

  @Schema(description = "Expected audience identifier in JWT claims", example = "api://enterprise-backend")
  private String audience;

  @Schema(description = "Whether HTTPS is strictly required for auth redirection", example = "true")
  private Boolean requireHttps;

  @Schema(description = "Spring CredHub base URI", example = "https://credhub.service.internal:8844")
  private String credHubBaseUri;

  @Schema(description = "Credential storage vault logical path", example = "/secret/production/database")
  private String secretVaultPath;
}

