package io.github.natswarchuan.module.storage.helper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.GcsCachedTokenDto;
import io.github.natswarchuan.module.storage.dto.GcsServiceAccountDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.util.GcsHttpTransportUtil;
import io.github.natswarchuan.module.storage.util.StorageHttpClientUtil;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.Signature;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Pure-Java OAuth2 JWT-bearer token issuer and expiry-aware cache for Google Cloud Storage REST
 * API calls using standard {@code SHA256withRSA} signatures and {@link HttpClient}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@AutoComponent
public final class GcsOAuthTokenHelper {

  private final AtomicReference<GcsCachedTokenDto> cachedTokenRef = new AtomicReference<>();
  private final ReentrantLock refreshLock = new ReentrantLock();

  /** Obtains a cached or freshly exchanged OAuth2 bearer access token for {@code account}. */
  public String getAccessToken(final GcsServiceAccountDto account) {
    final GcsCachedTokenDto snapshot = cachedTokenRef.get();
    if (isSnapshotValid(snapshot, account.getClientEmail())) {
      return snapshot.getAccessToken();
    }
    return exchangeFreshToken(account);
  }

  /** Checks whether the cached token belongs to {@code clientEmail} and has remaining headroom. */
  public boolean isCachedTokenValid(final String clientEmail) {
    return isSnapshotValid(cachedTokenRef.get(), clientEmail);
  }

  /** Validates an atomically captured token snapshot against account email and expiry buffer. */
  public boolean isSnapshotValid(final GcsCachedTokenDto snapshot, final String clientEmail) {
    if (Objects.isNull(snapshot)) {
      return false;
    }
    if (Objects.isNull(snapshot.getAccessToken())) {
      return false;
    }
    if (Objects.isNull(snapshot.getExpiresAt())) {
      return false;
    }
    if (!Objects.equals(clientEmail, snapshot.getClientEmail())) {
      return false;
    }
    final Instant threshold =
        Instant.now().plusSeconds(StorageConstant.GCS_TOKEN_REFRESH_BUFFER_SECONDS);
    return snapshot.getExpiresAt().isAfter(threshold);
  }

  /** Builds and signs an RS256 OAuth2 JWT assertion for {@code account}. */
  public String buildSignedJwtAssertion(final GcsServiceAccountDto account, final long nowEpoch) {
    try {
      final long expEpoch = nowEpoch + StorageConstant.GCS_DEFAULT_TOKEN_TTL_SECONDS;
      final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
      final ObjectNode header = mapper.createObjectNode();
      header.put(StorageConstant.JWT_HEADER_ALG_KEY, StorageConstant.JWT_ALG_RS256);
      header.put(StorageConstant.JWT_HEADER_TYP_KEY, StorageConstant.JWT_TYP_JWT);
      final ObjectNode claims = mapper.createObjectNode();
      claims.put(StorageConstant.JWT_CLAIM_ISS, account.getClientEmail());
      claims.put(StorageConstant.JWT_CLAIM_SCOPE, StorageConstant.GCS_OAUTH_SCOPE);
      claims.put(StorageConstant.JWT_CLAIM_AUD, account.getTokenUri());
      claims.put(StorageConstant.JWT_CLAIM_IAT, nowEpoch);
      claims.put(StorageConstant.JWT_CLAIM_EXP, expEpoch);
      final Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
      final String unsigned =
          encoder.encodeToString(mapper.writeValueAsBytes(header))
              + CommonConstant.DOT_STR
              + encoder.encodeToString(mapper.writeValueAsBytes(claims));
      final Signature signer = Signature.getInstance(StorageConstant.ALG_SHA256_WITH_RSA);
      signer.initSign(account.getPrivateKey());
      signer.update(unsigned.getBytes(StandardCharsets.UTF_8));
      return unsigned + CommonConstant.DOT_STR + encoder.encodeToString(signer.sign());
    } catch (final Exception ex) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS,
          StorageHttpClientUtil.redactSignedQueryTokens(ex.getMessage()));
    }
  }

  /** Exchanges a signed JWT assertion at {@code tokenUri} with interruptible lock safety. */
  public String exchangeFreshToken(final GcsServiceAccountDto account) {
    boolean locked = false;
    try {
      refreshLock.lockInterruptibly();
      locked = true;
      final GcsCachedTokenDto snapshot = cachedTokenRef.get();
      if (isSnapshotValid(snapshot, account.getClientEmail())) {
        return snapshot.getAccessToken();
      }
      final String assertion = buildSignedJwtAssertion(account, Instant.now().getEpochSecond());
      final String formBody =
          StorageConstant.OAUTH_FORM_GRANT_PREFIX
              + URLEncoder.encode(StorageConstant.GCS_JWT_BEARER_GRANT, StandardCharsets.UTF_8)
              + StorageConstant.OAUTH_FORM_ASSERTION_PREFIX
              + URLEncoder.encode(assertion, StandardCharsets.UTF_8);
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(account.getTokenUri()))
              .timeout(Duration.ofSeconds(StorageConstant.DEFAULT_STORAGE_HTTP_TIMEOUT_SECONDS))
              .header(CommonConstant.STR_CONTENT_TYPE, StorageConstant.CONTENT_TYPE_FORM_URLENCODED)
              .POST(HttpRequest.BodyPublishers.ofString(formBody))
              .build();
      try (HttpClient client = GcsHttpTransportUtil.createClient()) {
        final HttpResponse<String> response =
            client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return storeTokenResponse(account.getClientEmail(), response);
      }
    } catch (final StorageConfigurationException ex) {
      throw ex;
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_SIGNING_FAILED);
    } catch (final Exception ex) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_SIGNING_FAILED);
    } finally {
      if (locked) {
        refreshLock.unlock();
      }
    }
  }

  /** Parses and caches an OAuth2 JSON token response, failing closed on non-2xx HTTP status. */
  public String storeTokenResponse(
      final String clientEmail, final HttpResponse<String> response) throws Exception {
    if (response.statusCode() < StorageConstant.HTTP_STATUS_OK_MIN) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, String.valueOf(response.statusCode()));
    }
    if (response.statusCode() >= StorageConstant.HTTP_STATUS_REDIRECT_MIN) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, String.valueOf(response.statusCode()));
    }
    final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
    final JsonNode root = mapper.readTree(response.body());
    final String accessToken =
        root.path(StorageConstant.OAUTH_JSON_ACCESS_TOKEN).asText(CommonConstant.EMPTY_STRING);
    if (accessToken.isBlank()) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_UNCONFIGURED);
    }
    final long expiresIn =
        root.path(StorageConstant.OAUTH_JSON_EXPIRES_IN)
            .asLong(StorageConstant.GCS_DEFAULT_TOKEN_TTL_SECONDS);
    cachedTokenRef.set(
        GcsCachedTokenDto.builder()
            .clientEmail(clientEmail)
            .accessToken(accessToken)
            .expiresAt(Instant.now().plusSeconds(expiresIn))
            .build());
    return accessToken;
  }
}
