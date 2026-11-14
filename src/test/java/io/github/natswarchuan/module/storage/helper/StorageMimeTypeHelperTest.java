package io.github.natswarchuan.module.storage.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.storage.constant.StorageConstant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StorageMimeTypeHelperTest {

  private StorageMimeTypeHelper mimeTypeHelper;

  @BeforeEach
  void setUp() {
    mimeTypeHelper = new StorageMimeTypeHelper();
  }

  @Test
  @DisplayName("resolveContentType should honor explicit candidate or fallback to extension mapping")
  void testResolveContentType() {
    assertThat(mimeTypeHelper.resolveContentType("file.pdf", "application/pdf"))
        .isEqualTo("application/pdf");

    assertThat(mimeTypeHelper.resolveContentType("report.pdf", null))
        .isEqualTo("application/pdf");

    assertThat(mimeTypeHelper.resolveContentType("image.PNG", StorageConstant.DEFAULT_CONTENT_TYPE))
        .isEqualTo("image/png");

    assertThat(mimeTypeHelper.resolveContentType("data.json", null))
        .isEqualTo("application/json");

    assertThat(mimeTypeHelper.resolveContentType("unknown.xyz", null))
        .isEqualTo(StorageConstant.DEFAULT_CONTENT_TYPE);

    assertThat(mimeTypeHelper.resolveContentType(null, null))
        .isEqualTo(StorageConstant.DEFAULT_CONTENT_TYPE);
  }
}

