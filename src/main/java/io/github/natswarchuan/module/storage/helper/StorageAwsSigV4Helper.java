package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;

/**
 * Pure Java helper implementing AWS Signature Version 4 (SigV4) for S3 and S3-compatible presigned URLs.
 *
 * <p>Requires zero external AWS SDK dependencies, guaranteeing lightweight, self-contained execution.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@AutoComponent
@RequiredArgsConstructor
public final class StorageAwsSigV4Helper {

  private final StorageChecksumHelper checksumHelper;

  /**
   * Computes HMAC-SHA256 of data using the given raw key bytes.
   *
   * @param key raw key bytes
   * @param data payload string to authenticate
   * @return HMAC-SHA256 result bytes
   */
  public byte[] hmacSha256(final byte[] key, final String data) {
    if (Objects.isNull(key)) {
      throw new StorageException("hmacSha256", "key", "Signing key must not be null");
    }
    if (Objects.isNull(data)) {
      throw new StorageException("hmacSha256", "data", "Payload to sign must not be null");
    }
    try {
      final Mac mac = Mac.getInstance(StorageConstant.ALGORITHM_HMAC_SHA256);
      mac.init(new SecretKeySpec(key, StorageConstant.ALGORITHM_HMAC_SHA256));
      return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    } catch (final NoSuchAlgorithmException | InvalidKeyException ex) {
      throw new StorageException("hmacSha256", "signing", ex.getMessage());
    }
  }

  /**
   * Derives the AWS SigV4 4-tier signing key.
   *
   * @param secretKey AWS secret access key
   * @param dateStamp short date stamp (YYYYMMDD)
   * @param regionName AWS region (e.g. us-east-1)
   * @param serviceName service identifier (s3)
   * @return derived signing key bytes
   */
  public byte[] deriveSigningKey(
      final String secretKey,
      final String dateStamp,
      final String regionName,
      final String serviceName) {
    final byte[] kSecret = (StorageConstant.AWS4_PREFIX + secretKey).getBytes(StandardCharsets.UTF_8);
    final byte[] kDate = hmacSha256(kSecret, dateStamp);
    final byte[] kRegion = hmacSha256(kDate, regionName);
    final byte[] kService = hmacSha256(kRegion, serviceName);
    return hmacSha256(kService, StorageConstant.AWS4_REQUEST);
  }

  /**
   * Builds an AWS SigV4 presigned URL for direct GET or PUT access.
   *
   * @param host S3 host domain or IP
   * @param resourcePath bucket and object key path (e.g., /bucket/file.pdf)
   * @param accessKey AWS access key
   * @param secretKey AWS secret key
   * @param region AWS region
   * @param httpMethod HTTP method (GET or PUT)
   * @param expirationSeconds TTL duration in seconds
   * @return fully authenticated presigned URL
   */
  public String buildPresignedUrl(
      final String host,
      final String resourcePath,
      final String accessKey,
      final String secretKey,
      final String region,
      final String httpMethod,
      final long expirationSeconds) {
    final ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
    final String dateStamp = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
    final String amzDate = now.format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'"));
    final String credentialScope = dateStamp + "/" + region + "/" + StorageConstant.AWS_S3_SERVICE + "/" + StorageConstant.AWS4_REQUEST;
    final String encodedCredential = accessKey + "/" + credentialScope;

    final String queryPrefix = StorageConstant.PARAM_X_AMZ_ALGORITHM + "=" + StorageConstant.AWS_SIGV4_ALGORITHM
        + "&" + StorageConstant.PARAM_X_AMZ_CREDENTIAL + "=" + urlEncode(encodedCredential)
        + "&" + StorageConstant.PARAM_X_AMZ_DATE + "=" + amzDate
        + "&" + "X-Amz-Expires" + "=" + expirationSeconds
        + "&" + StorageConstant.PARAM_X_AMZ_SIGNED_HEADERS + "=host";

    final String canonicalUri = resourcePath.startsWith("/") ? resourcePath : "/" + resourcePath;
    final String canonicalHeaders = "host:" + host.toLowerCase() + "\n";
    final String signedHeaders = "host";
    final String payloadHash = "UNSIGNED-PAYLOAD";

    final String canonicalRequest = httpMethod.toUpperCase() + "\n"
        + canonicalUri + "\n"
        + queryPrefix + "\n"
        + canonicalHeaders + "\n"
        + signedHeaders + "\n"
        + payloadHash;

    final String canonicalRequestHash = checksumHelper.calculateSha256(canonicalRequest.getBytes(StandardCharsets.UTF_8));
    final String stringToSign = StorageConstant.AWS_SIGV4_ALGORITHM + "\n"
        + amzDate + "\n"
        + credentialScope + "\n"
        + canonicalRequestHash;

    final byte[] signingKey = deriveSigningKey(secretKey, dateStamp, region, StorageConstant.AWS_S3_SERVICE);
    final byte[] signatureBytes = hmacSha256(signingKey, stringToSign);
    final String signature = checksumHelper.encodeHex(signatureBytes);

    String protocol = "https://";
    if (host.startsWith("http")) {
      protocol = "";
    }
    return protocol + host + canonicalUri + "?" + queryPrefix + "&" + StorageConstant.PARAM_X_AMZ_SIGNATURE + "=" + signature;
  }

  /**
   * Encodes a string component safely using URL encoding.
   *
   * @param value raw string
   * @return percent-encoded string
   */
  public String urlEncode(final String value) {
    if (Objects.isNull(value)) {
      return "";
    }
    return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }
}

