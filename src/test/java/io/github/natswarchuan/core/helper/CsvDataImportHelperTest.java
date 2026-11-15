package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.service.ChunkedBatchProcessingService;
import io.github.natswarchuan.testapp.entity.Category;
import io.github.natswarchuan.testapp.entity.Product;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link CsvDataImportHelper} verifying RFC-4180 parsing,
 * column-to-field matching, type coercion and batch integration.
 *
 * @author NatswarChuan
 */
public class CsvDataImportHelperTest {

  private CsvDataImportHelper helper;
  private ProxyInvocationDependenciesHelper deps;
  private ChunkedBatchProcessingService batchService;

  @BeforeEach
  public void setUp() {
    helper = new CsvDataImportHelper();
    deps = mock(ProxyInvocationDependenciesHelper.class);
    batchService = mock(ChunkedBatchProcessingService.class);
    when(deps.getBatchProcessingService()).thenReturn(batchService);
  }

  @Test
  @DisplayName("Parse CSV Lines: correctly splits lines with standard newlines")
  public void parseCsvLines_ValidContent_ReturnsLines() {
    final String csv = "code,name,status\nCAT-01,Electronics,ACTIVE\r\nCAT-02,Books,ACTIVE";
    final List<String> lines = helper.parseCsvLines(csv);

    assertThat(lines).hasSize(3);
    assertThat(lines.get(0)).isEqualTo("code,name,status");
    assertThat(lines.get(1)).isEqualTo("CAT-01,Electronics,ACTIVE");
    assertThat(lines.get(2)).isEqualTo("CAT-02,Books,ACTIVE");
  }

  @Test
  @DisplayName("Parse CSV Lines: handles null and empty content safely")
  public void parseCsvLines_NullOrEmpty_ReturnsEmptyList() {
    assertThat(helper.parseCsvLines(null)).isEmpty();
    assertThat(helper.parseCsvLines("   ")).isEmpty();
  }

  @Test
  @DisplayName("Parse CSV Tokens: parses quoted fields containing commas")
  public void parseCsvRowTokens_QuotedCommaCell_PreservesCommaInsideCell() {
    final String line = "CAT-01,\"Electronics, Gadgets & Hardware\",ACTIVE";
    final List<String> tokens = helper.parseCsvRowTokens(line);

    assertThat(tokens).hasSize(3);
    assertThat(tokens.get(0)).isEqualTo("CAT-01");
    assertThat(tokens.get(1)).isEqualTo("Electronics, Gadgets & Hardware");
    assertThat(tokens.get(2)).isEqualTo("ACTIVE");
  }

  @Test
  @DisplayName("Parse CSV Tokens: handles escaped quotes RFC-4180")
  public void parseCsvRowTokens_EscapedDoubleQuotes_UnescapesProperly() {
    final String line = "PRD-01,\"The \"\"Best\"\" Laptop\",1299.99";
    final List<String> tokens = helper.parseCsvRowTokens(line);

    assertThat(tokens).hasSize(3);
    assertThat(tokens.get(0)).isEqualTo("PRD-01");
    assertThat(tokens.get(1)).isEqualTo("The \"Best\" Laptop");
    assertThat(tokens.get(2)).isEqualTo("1299.99");
  }

  @Test
  @DisplayName("Header Matching: matches snake_case header to camelCase entity field")
  public void findMatchingField_SnakeCaseHeader_MatchesCamelCaseField() {
    final Field field = helper.findMatchingField(Product.class, "stock_quantity");
    assertThat(field).isNotNull();
    assertThat(field.getName()).isEqualTo("stockQuantity");
  }

  @Test
  @DisplayName("Type Coercion: accurately converts strings to target reflection types")
  public void convertValueToFieldType_VariousTypes_ReturnsCoercedObject() {
    final Object bigDecimalVal = helper.convertValueToFieldType("199.99", BigDecimal.class);
    assertThat(bigDecimalVal).isEqualTo(new BigDecimal("199.99"));

    final Object intVal = helper.convertValueToFieldType("42", Integer.class);
    assertThat(intVal).isEqualTo(42);

    final Object primitiveIntVal = helper.convertValueToFieldType("42", int.class);
    assertThat(primitiveIntVal).isEqualTo(42);

    final Object boolVal = helper.convertValueToFieldType("true", Boolean.class);
    assertThat(boolVal).isEqualTo(Boolean.TRUE);

    final String sampleUuidStr = "0194e1a0-0000-7000-8000-000000000001";
    final Object uuidVal = helper.convertValueToFieldType(sampleUuidStr, UUID.class);
    assertThat(uuidVal).isEqualTo(UUID.fromString(sampleUuidStr));
  }

  @Test
  @DisplayName("Import CSV: end-to-end parses valid rows and calls chunked batch service")
  public void importCsv_ValidRecords_CallsBatchServiceAndReturnsSuccess() {
    final String csv = "code,name,description,status\n"
        + "CAT-10,Home & Living,Furniture and decor,ACTIVE\n"
        + "CAT-11,Fashion,Apparel and shoes,ACTIVE";

    final BatchExecutionResultDto batchOutput = BatchExecutionResultDto.builder()
        .totalSubmitted(2)
        .totalProcessed(2)
        .successCount(2)
        .failureCount(0)
        .errors(new ArrayList<>())
        .build();

    when(batchService.executeChunkedBatch(eq(Category.class), any(), anyInt()))
        .thenReturn(batchOutput);

    final BatchExecutionResultDto result = helper.importCsv(Category.class, csv, deps);

    assertThat(result).isNotNull();
    assertThat(result.getTotalSubmitted()).isEqualTo(2);
    assertThat(result.getSuccessCount()).isEqualTo(2);
    assertThat(result.getFailureCount()).isEqualTo(0);
  }

  @Test
  @DisplayName("Import CSV: captures row-level errors for unparseable data without crashing")
  public void importCsv_InvalidDataRow_CollectsRowErrors() {
    final String csv = "code,name,price\n"
        + "PRD-VALID,Good Product,99.99\n"
        + "PRD-BAD,Bad Product,not-a-number";

    final BatchExecutionResultDto batchOutput = BatchExecutionResultDto.builder()
        .totalSubmitted(1)
        .totalProcessed(1)
        .successCount(1)
        .failureCount(0)
        .errors(new ArrayList<>())
        .build();

    when(batchService.executeChunkedBatch(eq(Product.class), any(), anyInt()))
        .thenReturn(batchOutput);

    final BatchExecutionResultDto result = helper.importCsv(Product.class, csv, deps);

    assertThat(result).isNotNull();
    assertThat(result.getTotalSubmitted()).isEqualTo(2);
    assertThat(result.getSuccessCount()).isEqualTo(1);
    assertThat(result.getFailureCount()).isEqualTo(1);
    assertThat(result.getErrors()).hasSize(1);
    assertThat(result.getErrors().get(0).getRowIndex()).isEqualTo(3);
  }
}

