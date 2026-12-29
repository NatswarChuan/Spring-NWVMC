package io.github.natswarchuan.module.storage.dto;

import java.security.interfaces.RSAPrivateKey;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Parsed Google Cloud Platform service account credentials for pure-Java OAuth2 JWT assertions
 * and GCS V4 signed URL generation.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GcsServiceAccountDto {

  /** Service account email ({@code client_email}). */
  private String clientEmail;

  /** Parsed PKCS#8 RSA private key ({@code private_key}). */
  private RSAPrivateKey privateKey;

  /** OAuth2 token exchange URI ({@code token_uri}). */
  private String tokenUri;

  /** GCP project identifier ({@code project_id}). */
  private String projectId;
}
