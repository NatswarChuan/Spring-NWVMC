package io.github.natswarchuan.module.webhook.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.exception.WebhookDeliveryException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper class for computing cryptographic HMAC-SHA256 signatures for webhook payloads.
 * Conforms to industry standards used by Stripe, GitHub, and Shopify.
 *
 * @author NatswarChuan
 */
@AutoComponent
@Slf4j
public final class WebhookHmacSignerHelper {

  /**
   * Computes the HMAC-SHA256 signature string for the provided raw JSON payload.
   *
   * @param payload the serialized string payload to sign
   * @param secretKey the shared secret key
   * @return signature string formatted as "sha256=<hex-digest>"
   * @throws WebhookDeliveryException if key or algorithm is invalid
   */
  public String computeSignature(final String payload, final String secretKey) {
    log.info(WebhookConstant.LOG_SIGNATURE_START);

    if (Objects.isNull(secretKey)) {
      throw new WebhookDeliveryException(
          StandardHttpStatus.BAD_REQUEST,
          WebhookConstant.ERR_EMPTY_SECRET_KEY,
          CommonConstant.STR_SECRET_KEY_CANNOT_BE_NULL
      );
    }

    if (secretKey.isBlank()) {
      throw new WebhookDeliveryException(
          StandardHttpStatus.BAD_REQUEST,
          WebhookConstant.ERR_EMPTY_SECRET_KEY,
          CommonConstant.STR_SECRET_KEY_CANNOT_BE_BLANK
      );
    }

    String safePayload = CommonConstant.EMPTY_STRING;
    if (Objects.nonNull(payload)) {
      safePayload = payload;
    }

    try {
      SecretKeySpec keySpec = new SecretKeySpec(
          secretKey.getBytes(StandardCharsets.UTF_8),
          WebhookConstant.HMAC_SHA256_ALGORITHM
      );
      Mac mac = Mac.getInstance(WebhookConstant.HMAC_SHA256_ALGORITHM);
      mac.init(keySpec);
      byte[] rawHmac = mac.doFinal(safePayload.getBytes(StandardCharsets.UTF_8));
      String hexSignature = HexFormat.of().formatHex(rawHmac);

      log.info(WebhookConstant.LOG_SIGNATURE_FINISH);
      return WebhookConstant.SIGNATURE_PREFIX.concat(hexSignature);
    } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
      log.error(CommonConstant.STR_FAILED_TO_COMPUTE_HMAC_SHA256_SIGNAT, ex.getMessage());
      throw new WebhookDeliveryException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          WebhookConstant.ERR_WEBHOOK_DELIVERY_FAILED,
          ex.getMessage()
      );
    }
  }

  /**
   * Verifies whether an incoming header signature matches the expected computed signature.
   * Uses constant-time comparison to prevent timing attacks.
   *
   * @param payload raw payload received
   * @param secretKey shared secret key
   * @param headerSignature the signature sent in the HTTP header
   * @return true if valid signature, false otherwise
   */
  public boolean verifySignature(
      final String payload,
      final String secretKey,
      final String headerSignature) {
    if (Objects.isNull(headerSignature)) {
      return false;
    }

    if (headerSignature.isBlank()) {
      return false;
    }

    String expectedSignature = computeSignature(payload, secretKey);
    return constantTimeEquals(expectedSignature, headerSignature);
  }

  /**
   * Performs constant-time string comparison to defend against timing side-channel attacks.
   *
   * @param a first string
   * @param b second string
   * @return true if equal in constant time
   */
  public boolean constantTimeEquals(final String a, final String b) {
    if (Objects.isNull(a)) {
      return false;
    }
    if (Objects.isNull(b)) {
      return false;
    }

    byte[] bytesA = a.getBytes(StandardCharsets.UTF_8);
    byte[] bytesB = b.getBytes(StandardCharsets.UTF_8);

    if (bytesA.length != bytesB.length) {
      return false;
    }

    int result = 0;
    for (int i = 0; i < bytesA.length; i++) {
      result = result | (bytesA[i] ^ bytesB[i]);
    }

    if (result == 0) {
      return true;
    }
    return false;
  }
}

