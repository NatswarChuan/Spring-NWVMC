package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.helper.CsvDataImportHelper;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.security.dto.DatabasePolicyRuleDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacTargetDto;
import io.github.natswarchuan.module.security.helper.DatabaseRbacRuleMatcherHelper;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StoragePayloadLimitExceededException;
import io.github.natswarchuan.module.storage.util.FileStorageUploadGuardUtil;
import io.github.natswarchuan.module.studio.helper.SampleProtectedEjectEntity;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Focused regression tests for {@code 0.1.6} RBAC DENY normalization, pre-read upload extension
 * blocking, bounded upload HTTP 413 protection, and RFC-4180 multi-line CSV import parsing.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public class Wave016SecurityAndIoRegressionTest {

  @Test
  public void testDatabaseRbacDenyNormalizesRolePrefixAndCase() {
    final DatabaseRbacRuleMatcherHelper matcher = new DatabaseRbacRuleMatcherHelper();
    final DatabasePolicyRuleDto denyUser =
        DatabasePolicyRuleDto.builder()
            .resource("SampleProtectedEjectEntity")
            .action("findAll")
            .effect("deny")
            .allowedRoles(Set.of("USER"))
            .build();
    final DatabaseRbacTargetDto target =
        DatabaseRbacTargetDto.builder()
            .entityClass(SampleProtectedEjectEntity.class)
            .methodName("findAll")
            .build();
    assertThat(matcher.isMatchingDenyRuleForCaller(denyUser, target, List.of("ROLE_USER")))
        .isTrue();

    final DatabasePolicyRuleDto nullRoles =
        DatabasePolicyRuleDto.builder()
            .resource("SampleProtectedEjectEntity")
            .action("findAll")
            .effect("DENY")
            .allowedRoles(null)
            .build();
    assertThat(matcher.isMatchingDenyRuleForCaller(nullRoles, target, List.of("ROLE_USER")))
        .isFalse();
  }

  @Test
  public void testUploadGuardRejectsBlockedExtensionAndOversizedStream() {
    final FileStorageProperties props = new FileStorageProperties();
    assertThatThrownBy(
            () -> FileStorageUploadGuardUtil.assertExtensionAllowedBeforeRead("xss.svg", props))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(
            () -> FileStorageUploadGuardUtil.assertExtensionAllowedBeforeRead("page.html", props))
        .isInstanceOf(StorageConfigurationException.class);

    final MockMultipartFile oversized =
        new MockMultipartFile("file", "photo.png", "image/png", new byte[128]);
    assertThatThrownBy(
            () -> FileStorageUploadGuardUtil.readBoundedUploadBytes(oversized, 64L, "photo.png"))
        .isInstanceOf(StoragePayloadLimitExceededException.class);
  }

  @Test
  public void testCsvMultiLineQuotedFieldAndUnclosedQuoteRejection() {
    final CsvDataImportHelper csvHelper = new CsvDataImportHelper();
    final String multiLine = "code,name\n\"PRD-1\",\"Line1\nLine2\"";
    final List<String> rows = csvHelper.parseCsvLines(multiLine);
    assertThat(rows).hasSize(2);
    assertThat(rows.get(1)).contains("Line1\nLine2");

    assertThatThrownBy(() -> csvHelper.parseCsvLines("code,name\n\"PRD-1\",\"Unclosed"))
        .isInstanceOf(InvalidParameterException.class);
  }
}
