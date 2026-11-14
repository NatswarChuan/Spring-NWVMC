package io.github.natswarchuan.module.storage.helper;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StorageChecksumHelperTest {

  private StorageChecksumHelper checksumHelper;

  @BeforeEach
  void setUp() {
    checksumHelper = new StorageChecksumHelper();
  }

  @Test
  @DisplayName("calculateSha256 should compute expected hex digest for known input")
  void testCalculateSha256() {
    assertThat(checksumHelper.calculateSha256(null)).isEmpty();

    final byte[] emptyBytes = new byte[0];
    final String emptySha256 = checksumHelper.calculateSha256(emptyBytes);
    assertThat(emptySha256).isEqualTo("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");

    final byte[] helloBytes = "Hello World".getBytes(StandardCharsets.UTF_8);
    final String helloSha256 = checksumHelper.calculateSha256(helloBytes);
    assertThat(helloSha256).isEqualTo("a591a6d40bf420404a011733cfb7b190d62c65bf0bcda32b57b277d9ad9f146e");
  }

  @Test
  @DisplayName("encodeHex should handle null safely")
  void testEncodeHexNull() {
    assertThat(checksumHelper.encodeHex(null)).isEmpty();
  }
}

