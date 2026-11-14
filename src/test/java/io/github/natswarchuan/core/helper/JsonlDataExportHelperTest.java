package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Unit tests verifying JSON Lines streaming export helper capabilities.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class JsonlDataExportHelperTest {

  private ObjectMapper objectMapper;
  private DynamicJpaExecutionHelper jpaExecutionHelper;
  private JsonlDataExportHelper exportHelper;

  @BeforeEach
  public void setUp() {
    objectMapper = new ObjectMapper();
    jpaExecutionHelper = Mockito.mock(DynamicJpaExecutionHelper.class);
    exportHelper = new JsonlDataExportHelper(objectMapper, jpaExecutionHelper);
  }

  @Test
  @DisplayName("Should successfully serialize entity records to JSON Lines format with newline delimiter")
  public void shouldSerializeRecordsToJsonlSuccessfully() {
    final List<TestRecord> records = new ArrayList<>();
    records.add(TestRecord.builder().id("1").name("Alpha").price(100.0).build());
    records.add(TestRecord.builder().id("2").name("Beta").price(250.5).build());

    final DynamicQueryRequestDto queryDto = DynamicQueryRequestDto.builder()
        .page(0)
        .size(20)
        .build();

    Mockito.when(jpaExecutionHelper.fetchMatchingRecords(Mockito.eq(TestRecord.class), Mockito.any(), Mockito.eq(true)))
        .thenReturn(records);

    final String jsonl = exportHelper.executeJsonlExport(TestRecord.class, queryDto);

    Assertions.assertNotNull(jsonl);
    Assertions.assertTrue(jsonl.contains("\"name\":\"Alpha\""));
    Assertions.assertTrue(jsonl.contains("\"name\":\"Beta\""));
    final String[] lines = jsonl.split(CommonConstant.NEW_LINE);
    Assertions.assertEquals(2, lines.length);
  }

  @Test
  @DisplayName("Should return empty string when record list is empty")
  public void shouldReturnEmptyStringWhenNoRecordsMatch() {
    final DynamicQueryRequestDto queryDto = DynamicQueryRequestDto.builder()
        .page(0)
        .size(20)
        .build();

    Mockito.when(jpaExecutionHelper.fetchMatchingRecords(Mockito.eq(TestRecord.class), Mockito.any(), Mockito.eq(true)))
        .thenReturn(new ArrayList<>());

    final String jsonl = exportHelper.executeJsonlExport(TestRecord.class, queryDto);

    Assertions.assertNotNull(jsonl);
    Assertions.assertTrue(jsonl.isEmpty());
  }

  @Test
  @DisplayName("Should safely handle null record in appendRecordAsJsonLine")
  public void shouldSafelyHandleNullRecord() {
    final StringBuilder sb = new StringBuilder();
    exportHelper.appendRecordAsJsonLine(null, sb);
    Assertions.assertEquals(0, sb.length());
  }

  @Test
  @DisplayName("Should safely return empty string when serializing null object")
  public void shouldReturnEmptyStringWhenTargetIsNull() {
    final String json = exportHelper.serializeObjectToJson(null);
    Assertions.assertEquals(CommonConstant.EMPTY_STRING, json);
  }

  @lombok.Getter
  @lombok.Builder
  @lombok.NoArgsConstructor
  @lombok.AllArgsConstructor
  public static class TestRecord {
    private String id;
    private String name;
    private Double price;
  }
}

