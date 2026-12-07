package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying RFC-4180 CSV escaping and OWASP formula-injection neutralization.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class CsvExportFormattingUtilTest {

  @Test
  @DisplayName("escapeCsvCell: quotes standard values and escapes embedded double quotes")
  public void escapeCsvCell_StandardAndQuotedValues_FormatsRfc4180() {
    assertThat(CsvExportFormattingUtil.escapeCsvCell(null)).isEmpty();
    assertThat(CsvExportFormattingUtil.escapeCsvCell("Laptop \"Pro\""))
        .isEqualTo("\"Laptop \"\"Pro\"\"\"");
  }

  @Test
  @DisplayName("escapeCsvCell: neutralizes spreadsheet formula triggers =, +, -, @, tab, cr")
  public void escapeCsvCell_FormulaTriggers_PrefixesSingleQuote() {
    assertThat(CsvExportFormattingUtil.escapeCsvCell("=CMD('calc')")).isEqualTo("\"'=CMD('calc')\"");
    assertThat(CsvExportFormattingUtil.escapeCsvCell("+SUM(A1:A2)")).isEqualTo("\"'+SUM(A1:A2)\"");
    assertThat(CsvExportFormattingUtil.escapeCsvCell("-1+2")).isEqualTo("\"'-1+2\"");
    assertThat(CsvExportFormattingUtil.escapeCsvCell("@SUM(1,2)")).isEqualTo("\"'@SUM(1,2)\"");
    assertThat(CsvExportFormattingUtil.escapeCsvCell("\t=1")).isEqualTo("\"'\t=1\"");
    assertThat(CsvExportFormattingUtil.escapeCsvCell("  =HYPERLINK()"))
        .isEqualTo("\"'  =HYPERLINK()\"");
  }
}
