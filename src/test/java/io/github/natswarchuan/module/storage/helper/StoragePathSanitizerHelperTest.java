package io.github.natswarchuan.module.storage.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StoragePathSanitizerHelperTest {

  private StoragePathSanitizerHelper pathSanitizerHelper;

  @BeforeEach
  void setUp() {
    pathSanitizerHelper = new StoragePathSanitizerHelper();
  }

  @Test
  @DisplayName("sanitizeFileName should sanitize illegal characters and strip paths")
  void testSanitizeFileName() {
    assertThat(pathSanitizerHelper.sanitizeFileName(null)).isEqualTo("file.bin");
    assertThat(pathSanitizerHelper.sanitizeFileName("   ")).isEqualTo("file.bin");
    assertThat(pathSanitizerHelper.sanitizeFileName("folder/sub/invoice.pdf")).isEqualTo("invoice.pdf");
    assertThat(pathSanitizerHelper.sanitizeFileName("folder\\sub\\report.xlsx")).isEqualTo("report.xlsx");
    assertThat(pathSanitizerHelper.sanitizeFileName("my special file@2026.png")).isEqualTo("my_special_file_2026.png");
  }

  @Test
  @DisplayName("validateSafePath should reject path traversal sequences")
  void testValidateSafePath() {
    pathSanitizerHelper.validateSafePath(null);
    pathSanitizerHelper.validateSafePath("documents/2026");

    assertThatThrownBy(() -> pathSanitizerHelper.validateSafePath("../secret"))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> pathSanitizerHelper.validateSafePath("documents/\0/file"))
        .isInstanceOf(StorageConfigurationException.class);
  }

  @Test
  @DisplayName("extractExtension should return clean lowercase extension")
  void testExtractExtension() {
    assertThat(pathSanitizerHelper.extractExtension(null)).isEmpty();
    assertThat(pathSanitizerHelper.extractExtension("noextension")).isEmpty();
    assertThat(pathSanitizerHelper.extractExtension("trailingdot.")).isEmpty();
    assertThat(pathSanitizerHelper.extractExtension("document.PDF")).isEqualTo("pdf");
    assertThat(pathSanitizerHelper.extractExtension("archive.tar.gz")).isEqualTo("gz");
  }
}

