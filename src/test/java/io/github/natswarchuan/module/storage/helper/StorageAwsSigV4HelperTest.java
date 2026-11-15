package io.github.natswarchuan.module.storage.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.module.storage.dto.PresignedUrlSigningRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StorageAwsSigV4HelperTest {

  private StorageAwsSigV4Helper sigV4Helper;

  @BeforeEach
  void setUp() {
    final StorageChecksumHelper checksumHelper = new StorageChecksumHelper();
    sigV4Helper = new StorageAwsSigV4Helper(checksumHelper);
  }

  @Test
  @DisplayName("buildPresignedUrl should generate valid AWS SigV4 query string url")
  void testBuildPresignedUrl() {
    final String url =
        sigV4Helper.buildPresignedUrl(
            PresignedUrlSigningRequestDto.builder()
                .host("mybucket.s3.us-east-1.amazonaws.com")
                .resourcePath("/documents/report.pdf")
                .accessKey("AKIAIOSFODNN7EXAMPLE")
                .secretKey("wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY")
                .region("us-east-1")
                .httpMethod("GET")
                .expirationSeconds(900L)
                .build());

    assertThat(url).isNotNull();
    assertThat(url).contains("https://mybucket.s3.us-east-1.amazonaws.com/documents/report.pdf");
    assertThat(url).contains("X-Amz-Algorithm=AWS4-HMAC-SHA256");
    assertThat(url).contains("X-Amz-Credential=AKIAIOSFODNN7EXAMPLE");
    assertThat(url).contains("X-Amz-Expires=900");
    assertThat(url).contains("X-Amz-Signature=");
  }

  @Test
  @DisplayName("hmacSha256 should throw on null arguments")
  void testHmacSha256GuardClauses() {
    assertThatThrownBy(() -> sigV4Helper.hmacSha256(null, "data"))
        .isInstanceOf(StorageException.class);
    assertThatThrownBy(() -> sigV4Helper.hmacSha256(new byte[16], null))
        .isInstanceOf(StorageException.class);
  }
}

