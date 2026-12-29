package io.github.natswarchuan.module.storage.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.GcsServiceAccountDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Objects;

/**
 * Pure stateless parser loading GCP service account JSON files and PKCS#8 RSA private keys without
 * external Google Cloud SDK dependencies.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class GcsCredentialsParserUtil {

  private GcsCredentialsParserUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Reads and parses a GCP service account JSON file from disk. */
  public static GcsServiceAccountDto parseFromPath(
      final String credentialsPath, final String tokenUriOverride) {
    if (Objects.isNull(credentialsPath)) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_UNCONFIGURED);
    }
    if (credentialsPath.isBlank()) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_UNCONFIGURED);
    }
    try {
      final String json = Files.readString(Path.of(credentialsPath.trim()), StandardCharsets.UTF_8);
      return parseFromJson(json, tokenUriOverride);
    } catch (final StorageConfigurationException ex) {
      throw ex;
    } catch (final Exception ex) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, ex.getMessage());
    }
  }

  /** Parses service account JSON content into a {@link GcsServiceAccountDto}. */
  public static GcsServiceAccountDto parseFromJson(
      final String rawJson, final String tokenUriOverride) {
    try {
      final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
      final JsonNode root = mapper.readTree(rawJson);
      final String email = requireText(root, StorageConstant.GCS_JSON_CLIENT_EMAIL);
      final String pem = requireText(root, StorageConstant.GCS_JSON_PRIVATE_KEY);
      final String defaultTokenUri =
          root.path(StorageConstant.GCS_JSON_TOKEN_URI)
              .asText(StorageConstant.DEFAULT_GCS_TOKEN_URI);
      final String tokenUri = resolveTokenUri(tokenUriOverride, defaultTokenUri);
      final String projectId = root.path(StorageConstant.GCS_JSON_PROJECT_ID).asText(null);
      return GcsServiceAccountDto.builder()
          .clientEmail(email)
          .privateKey(decodePkcs8RsaKey(pem))
          .tokenUri(tokenUri)
          .projectId(projectId)
          .build();
    } catch (final StorageConfigurationException ex) {
      throw ex;
    } catch (final Exception ex) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, ex.getMessage());
    }
  }

  /** Resolves explicit override token URI when non-blank. */
  public static String resolveTokenUri(final String overrideUri, final String fallbackUri) {
    if (Objects.isNull(overrideUri)) {
      return fallbackUri;
    }
    if (overrideUri.isBlank()) {
      return fallbackUri;
    }
    return overrideUri.trim();
  }

  /** Extracts a required non-blank text field from service account JSON. */
  public static String requireText(final JsonNode root, final String fieldName) {
    final JsonNode node = root.get(fieldName);
    if (Objects.isNull(node)) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_UNCONFIGURED);
    }
    final String value = node.asText(CommonConstant.EMPTY_STRING).trim();
    if (value.isEmpty()) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_UNCONFIGURED);
    }
    return value;
  }

  /** Decodes a PKCS#8 PEM-encoded RSA private key. */
  public static RSAPrivateKey decodePkcs8RsaKey(final String pemContent) throws Exception {
    final String stripped =
        pemContent
            .replace(StorageConstant.PEM_HEADER_PRIVATE_KEY, CommonConstant.EMPTY_STRING)
            .replace(StorageConstant.PEM_FOOTER_PRIVATE_KEY, CommonConstant.EMPTY_STRING)
            .replace(StorageConstant.ESCAPED_NEWLINE_LITERAL, CommonConstant.EMPTY_STRING)
            .replaceAll(StorageConstant.REGEX_WHITESPACE, CommonConstant.EMPTY_STRING);
    final byte[] derBytes = Base64.getDecoder().decode(stripped);
    final KeyFactory factory = KeyFactory.getInstance(StorageConstant.ALG_RSA);
    return (RSAPrivateKey) factory.generatePrivate(new PKCS8EncodedKeySpec(derBytes));
  }
}
