package io.github.natswarchuan.core.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.module.schema.constant.SchemaConstant;
import io.github.natswarchuan.testapp.TestHostApplication;
import io.github.natswarchuan.testapp.entity.Category;
import io.github.natswarchuan.testapp.entity.Product;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.SneakyThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end integration tests for automated dynamic proxy controller generation.
 *
 * @author NatswarChuan
 */
@SpringBootTest(classes = TestHostApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles(TestConstant.PROFILE_TEST)
public class DynamicProxyAutoApiIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Test
  @DisplayName("Full Lifecycle: automatically generates full RESTful API for Category and Product kem loc by Relationship")
  public void dynamicProxyControllers_FullCrudFilterSortAndRelationshipQuery_WorksEndToEnd() {
    verifyMetadataAndCreateProducts();
  }

  @SneakyThrows
  public void verifyMetadataAndCreateProducts() {
    mockMvc.perform(get(TestConstant.PRODUCTS_ENDPOINT + ApiEndpointConstant.PATH_METADATA))
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(CommonConstant.CODE_SUCCESS))
        .andExpect(jsonPath(TestConstant.JSON_DATA_ENTITY_NAME).value(TestConstant.PRODUCT_BASE))
        .andExpect(
            jsonPath(TestConstant.JSON_DATA_ENDPOINT_PATH).value(TestConstant.PRODUCTS_ENDPOINT)
        )
        .andExpect(
            jsonPath(TestConstant.JSON_DATA_REL_0_NAME).value(TestConstant.REL_CATEGORY)
        );

    final Category savedCategory = createSampleCategory();
    createSampleProductsBatch(savedCategory);
    final String firstProductId = verifyFilterSortAndKeyset();
    verifyUpdateDeleteAndTrash(firstProductId, savedCategory);
  }

  @SneakyThrows
  public Category createSampleCategory() {
    final Category electronicsCategory = Category.builder()
        .code(TestConstant.SAMPLE_CAT_CODE)
        .name(TestConstant.SAMPLE_CAT_NAME)
        .description(TestConstant.SAMPLE_CAT_DESC)
        .status(CommonConstant.STATUS_ACTIVE)
        .build();

    final MvcResult categoryResult = mockMvc.perform(
            post(TestConstant.CATEGORIES_ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(electronicsCategory))
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath(TestConstant.JSON_DATA_ID).exists())
        .andExpect(jsonPath(TestConstant.JSON_DATA_CODE).value(TestConstant.SAMPLE_CAT_CODE))
        .andReturn();

    final JsonNode categoryJson = objectMapper.readTree(
        categoryResult.getResponse().getContentAsString()
    );
    final UUID categoryId = UUID.fromString(
        categoryJson.at(TestConstant.PTR_DATA_ID).asText()
    );
    return Category.builder()
        .id(categoryId)
        .code(TestConstant.SAMPLE_CAT_CODE)
        .name(TestConstant.SAMPLE_CAT_NAME)
        .status(CommonConstant.STATUS_ACTIVE)
        .build();
  }

  @SneakyThrows
  public void createSampleProductsBatch(final Category savedCategory) {
    final Product laptop = Product.builder()
        .sku(TestConstant.SAMPLE_SKU_LAPTOP)
        .name(TestConstant.SAMPLE_NAME_LAPTOP)
        .price(new BigDecimal(TestConstant.SAMPLE_PRICE_LAPTOP))
        .stockQuantity(TestConstant.STOCK_25)
        .status(CommonConstant.STATUS_ACTIVE)
        .category(savedCategory)
        .build();

    final Product smartphone = Product.builder()
        .sku(TestConstant.SAMPLE_SKU_PHONE)
        .name(TestConstant.SAMPLE_NAME_PHONE)
        .price(new BigDecimal(TestConstant.SAMPLE_PRICE_PHONE))
        .stockQuantity(TestConstant.STOCK_50)
        .status(CommonConstant.STATUS_ACTIVE)
        .category(savedCategory)
        .build();

    mockMvc.perform(
            post(TestConstant.PRODUCTS_ENDPOINT + ApiEndpointConstant.PATH_BATCH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(List.of(laptop, smartphone)))
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath(TestConstant.JSON_DATA_LENGTH).value(CommonConstant.TWO));
  }

  @SneakyThrows
  public String verifyFilterSortAndKeyset() {
    final MvcResult pageResult = mockMvc.perform(
            get(TestConstant.PRODUCTS_ENDPOINT)
                .param(TestConstant.EXPECTED_CATEGORY_CODE_FIELD, TestConstant.SAMPLE_CAT_CODE)
                .param(TestConstant.KEY_CATEGORY_NAME_LIKE, TestConstant.VAL_ELECTRONICS)
                .param(TestConstant.KEY_PRICE_GTE, TestConstant.VAL_PRICE_1000)
                .param(ApiEndpointConstant.PARAM_SORT, TestConstant.COL_PRICE)
                .param(ApiEndpointConstant.PARAM_DIR, CommonConstant.SORT_DESC)
                .param(ApiEndpointConstant.PARAM_PAGE, ApiEndpointConstant.DEFAULT_PAGE_STR)
                .param(ApiEndpointConstant.PARAM_SIZE, ApiEndpointConstant.DEFAULT_SIZE_STR)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath(TestConstant.JSON_DATA_TOTAL_ELEMENTS).value(CommonConstant.TWO))
        .andExpect(
            jsonPath(TestConstant.JSON_DATA_CONTENT_0_SKU).value(TestConstant.SAMPLE_SKU_LAPTOP)
        )
        .andExpect(
            jsonPath(TestConstant.JSON_DATA_CONTENT_0_CAT_CODE).value(TestConstant.SAMPLE_CAT_CODE)
        )
        .andExpect(jsonPath(TestConstant.JSON_DATA_NEXT_CURSOR).exists())
        .andReturn();

    final String firstProductId = objectMapper.readTree(
        pageResult.getResponse().getContentAsString()
    ).at(TestConstant.PTR_CONTENT_0_ID).asText();

    final MvcResult keysetFirstPage = mockMvc.perform(
            get(TestConstant.PRODUCTS_ENDPOINT + ApiEndpointConstant.PATH_KEYSET)
                .param(ApiEndpointConstant.PARAM_SIZE, TestConstant.SIZE_ONE_STR)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath(TestConstant.JSON_DATA_CONTENT_LENGTH).value(CommonConstant.ONE))
        .andExpect(jsonPath(TestConstant.JSON_DATA_NEXT_CURSOR).isNotEmpty())
        .andReturn();

    final String cursorId = objectMapper.readTree(
        keysetFirstPage.getResponse().getContentAsString()
    ).at(TestConstant.PTR_NEXT_CURSOR).asText();

    mockMvc.perform(
            get(TestConstant.PRODUCTS_ENDPOINT + ApiEndpointConstant.PATH_KEYSET)
                .param(ApiEndpointConstant.PARAM_AFTER_ID, cursorId)
                .param(ApiEndpointConstant.PARAM_SIZE, TestConstant.SIZE_ONE_STR)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath(TestConstant.JSON_DATA_CONTENT_LENGTH).value(CommonConstant.ONE));

    return firstProductId;
  }

  @SneakyThrows
  public void verifyUpdateDeleteAndTrash(
      final String firstProductId,
      final Category savedCategory) {
    mockMvc.perform(
            get(TestConstant.PRODUCTS_ENDPOINT + ApiEndpointConstant.PATH_COUNT)
                .param(ApiEndpointConstant.PARAM_SEARCH, TestConstant.SEARCH_ULTRABOOK)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath(TestConstant.JSON_DATA).value(CommonConstant.ONE));

    mockMvc.perform(
            get(TestConstant.PRODUCTS_ENDPOINT + ApiEndpointConstant.PATH_ALL)
                .param(TestConstant.KEY_STATUS_IN, TestConstant.STATUS_IN_ACTIVE_PENDING)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath(TestConstant.JSON_DATA_LENGTH).value(CommonConstant.TWO));

    final String itemUrl =
        TestConstant.PRODUCTS_ENDPOINT + CommonConstant.SLASH_SEPARATOR + firstProductId;
    mockMvc.perform(get(itemUrl))
        .andExpect(status().isOk())
        .andExpect(jsonPath(TestConstant.JSON_DATA_ID).value(firstProductId));

    final Product patchPayload = Product.builder().stockQuantity(TestConstant.STOCK_99).build();
    mockMvc.perform(
            patch(itemUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(patchPayload))
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath(TestConstant.JSON_DATA_STOCK).value(TestConstant.STOCK_99));

    final Product putPayload = Product.builder()
        .sku(TestConstant.SAMPLE_SKU_LAPTOP)
        .name(TestConstant.SAMPLE_NAME_LAPTOP_UPDATED)
        .price(new BigDecimal(TestConstant.SAMPLE_PRICE_LAPTOP_UPDATED))
        .stockQuantity(TestConstant.STOCK_80)
        .status(CommonConstant.STATUS_ACTIVE)
        .category(savedCategory)
        .build();

    mockMvc.perform(
            put(itemUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(putPayload))
        )
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(TestConstant.JSON_DATA_NAME).value(TestConstant.SAMPLE_NAME_LAPTOP_UPDATED)
        );

    mockMvc.perform(delete(itemUrl)).andExpect(status().isOk());

    mockMvc.perform(get(itemUrl))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(ErrorConstant.ERR_RESOURCE_NOT_FOUND));
  }

  @Test
  @DisplayName("Validation & Error Handling: returns HTTP 400 when tao entity thieu field bat buoc or loc sai field")
  @SneakyThrows
  public void dynamicProxyControllers_InvalidPayloadOrFilter_Returns400BadRequest() {
    final Category invalidCategory = Category.builder()
        .code(CommonConstant.EMPTY_STRING)
        .name(CommonConstant.EMPTY_STRING)
        .status(CommonConstant.STATUS_ACTIVE)
        .build();

    mockMvc.perform(
            post(TestConstant.CATEGORIES_ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidCategory))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(ErrorConstant.ERR_VALIDATION_FAILED));

    mockMvc.perform(
            get(TestConstant.PRODUCTS_ENDPOINT)
                .param(TestConstant.KEY_NON_EXISTENT_EQ, TestConstant.SAMPLE_CAT_CODE)
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(ErrorConstant.ERR_INVALID_PARAMETER));

    assertThat(invalidCategory.getStatus()).isEqualTo(CommonConstant.STATUS_ACTIVE);
  }

  @Test
  @DisplayName("Health Endpoint: returns HTTP 200 with entity runtime health status")
  @SneakyThrows
  public void dynamicProxyControllers_GetEntityHealth_Returns200AndHealthStatus() {
    mockMvc.perform(get(TestConstant.PRODUCTS_ENDPOINT + ApiEndpointConstant.PATH_ENTITY_HEALTH))
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(CommonConstant.CODE_SUCCESS))
        .andExpect(jsonPath(TestConstant.JSON_DATA_STATUS).value(CommonConstant.STATUS_ACTIVE))
        .andExpect(jsonPath(TestConstant.JSON_DATA_ENTITY_NAME).value(TestConstant.PRODUCT_BASE));
  }

  @Test
  @DisplayName("Bulk CSV Ingestion Endpoint: returns HTTP 200 with batch execution metrics")
  @SneakyThrows
  public void dynamicProxyControllers_ImportCsv_ParsesAndPersistsRecordsSuccessfully() {
    final String csvData = "code,name,description,status\n"
        + "CAT-CSV-01,Home Appliance,Smart appliances,ACTIVE\n"
        + "CAT-CSV-02,Office Furniture,Ergonomic desks,ACTIVE";

    mockMvc.perform(
            post(TestConstant.CATEGORIES_ENDPOINT + ApiEndpointConstant.PATH_IMPORT_CSV)
                .contentType(ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8)
                .content(csvData)
        )
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(CommonConstant.CODE_SUCCESS))
        .andExpect(jsonPath(TestConstant.JSON_DATA_TOTAL_SUBMITTED).value(CommonConstant.TWO))
        .andExpect(jsonPath(TestConstant.JSON_DATA_SUCCESS_COUNT).value(CommonConstant.TWO));
  }

  @Test
  @DisplayName("Bulk JSONL Ingestion Endpoint: returns HTTP 200 with batch execution metrics")
  @SneakyThrows
  public void dynamicProxyControllers_ImportJsonl_ParsesAndPersistsRecordsSuccessfully() {
    final String jsonlData = "{\"code\":\"CAT-JSONL-01\",\"name\":\"Audio Devices\",\"description\":\"Headphones and speakers\",\"status\":\"ACTIVE\"}\n"
        + "{\"code\":\"CAT-JSONL-02\",\"name\":\"Wearables\",\"description\":\"Smart watches\",\"status\":\"ACTIVE\"}";

    mockMvc.perform(
            post(TestConstant.CATEGORIES_ENDPOINT + ApiEndpointConstant.PATH_IMPORT_JSONL)
                .contentType(ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE)
                .content(jsonlData)
        )
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(CommonConstant.CODE_SUCCESS))
        .andExpect(jsonPath(TestConstant.JSON_DATA_TOTAL_SUBMITTED).value(CommonConstant.TWO))
        .andExpect(jsonPath(TestConstant.JSON_DATA_SUCCESS_COUNT).value(CommonConstant.TWO));
  }

  @Test
  @DisplayName("RFC 6902 JSON Patch Endpoint: evaluates atomic operations and updates entity")
  @SneakyThrows
  public void dynamicProxyControllers_PatchRfc6902_EvaluatesOperationsSuccessfully() {
    final Category category = Category.builder()
        .code("CAT-PATCH-01")
        .name("Before Patch")
        .description("Old description")
        .status(CommonConstant.STATUS_ACTIVE)
        .build();

    final MvcResult createResult = mockMvc.perform(
            post(TestConstant.CATEGORIES_ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(category))
        )
        .andExpect(status().isCreated())
        .andReturn();

    final String categoryId = objectMapper.readTree(createResult.getResponse().getContentAsString())
        .at(TestConstant.PTR_DATA_ID).asText();

    final String patchOps = "[{\"op\":\"test\",\"path\":\"/name\",\"value\":\"Before Patch\"},"
        + "{\"op\":\"replace\",\"path\":\"/name\",\"value\":\"After RFC6902 Patch\"}]";

    mockMvc.perform(
            patch(TestConstant.CATEGORIES_ENDPOINT + "/" + categoryId + "/patch-rfc6902")
                .contentType(ApiEndpointConstant.MEDIA_TYPE_APPLICATION_JSON_PATCH_VALUE)
                .content(patchOps)
        )
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(CommonConstant.CODE_SUCCESS))
        .andExpect(jsonPath("$.data.name").value("After RFC6902 Patch"));
  }

  @Test
  @DisplayName("Bulk JSONL Export Endpoint: streams newline-delimited JSON entity records")
  @SneakyThrows
  public void dynamicProxyControllers_ExportJsonl_StreamsNewlineDelimitedJsonSuccessfully() {
    final MvcResult exportResult = mockMvc.perform(
            get(TestConstant.CATEGORIES_ENDPOINT + ApiEndpointConstant.PATH_EXPORT_JSONL)
                .accept(ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE)
        )
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andReturn();

    final String jsonlContent = exportResult.getResponse().getContentAsString();
    assertThat(jsonlContent).isNotNull();
  }

  @Test
  @DisplayName("Entity Diff Comparison Endpoint: returns field discrepancies between two entities")
  @SneakyThrows
  public void dynamicProxyControllers_CompareEntityDiff_ReturnsDiscrepanciesSuccessfully() {
    final Category cat1 = Category.builder()
        .code("CAT-DIFF-01")
        .name("Version 1 Name")
        .description("Desc 1")
        .status(CommonConstant.STATUS_ACTIVE)
        .build();

    final Category cat2 = Category.builder()
        .code("CAT-DIFF-02")
        .name("Version 2 Name")
        .description("Desc 2")
        .status(CommonConstant.STATUS_ACTIVE)
        .build();

    final MvcResult res1 = mockMvc.perform(
            post(TestConstant.CATEGORIES_ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cat1))
        )
        .andExpect(status().isCreated())
        .andReturn();

    final MvcResult res2 = mockMvc.perform(
            post(TestConstant.CATEGORIES_ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cat2))
        )
        .andExpect(status().isCreated())
        .andReturn();

    final String id1 = objectMapper.readTree(res1.getResponse().getContentAsString()).at(TestConstant.PTR_DATA_ID).asText();
    final String id2 = objectMapper.readTree(res2.getResponse().getContentAsString()).at(TestConstant.PTR_DATA_ID).asText();

    mockMvc.perform(
            get(TestConstant.CATEGORIES_ENDPOINT + "/" + id1 + "/diff")
                .param(ApiEndpointConstant.PARAM_TARGET_ID, id2)
        )
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(CommonConstant.CODE_SUCCESS))
        .andExpect(jsonPath("$.data.entityName").value("Category"))
        .andExpect(jsonPath("$.data.totalDifferences").isNumber());
  }

  @Test
  @DisplayName("Nested Sub-Resource Wildcard Navigation: resolves arbitrary-depth sub-resources with filters")
  @SneakyThrows
  public void dynamicProxyControllers_NavigateSubResources_ResolvesNestedPathsWithFilters() {
    final Category cat = Category.builder()
        .code("CAT-SUB-01")
        .name("Sub-Resource Test Category")
        .description("Testing Arbitrary Depth Sub-Resources")
        .status(CommonConstant.STATUS_ACTIVE)
        .build();

    final MvcResult res = mockMvc.perform(
            post(TestConstant.CATEGORIES_ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cat))
        )
        .andExpect(status().isCreated())
        .andReturn();

    final String catId = objectMapper.readTree(res.getResponse().getContentAsString()).at(TestConstant.PTR_DATA_ID).asText();

    mockMvc.perform(
            get(TestConstant.CATEGORIES_ENDPOINT + "/" + catId + "/products")
                .param("page", "0")
                .param("size", "10")
        )
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(CommonConstant.CODE_SUCCESS))
        .andExpect(jsonPath("$.data.rootEntityName").value("Category"))
        .andExpect(jsonPath("$.data.subResourcePath").value("products"))
        .andExpect(jsonPath("$.data.collection").value(true));
  }

  @Test
  @DisplayName("Schema & 404 Localization: TypeScript, JSON Schema return 200 and unknown route returns clean 404")
  @SneakyThrows
  public void dynamicProxyControllers_SchemaEndpointsAnd404_WorkWithoutErrors() {
    mockMvc
        .perform(get(TestConstant.CATEGORIES_ENDPOINT + ApiEndpointConstant.PATH_SCHEMA_TYPESCRIPT))
        .andExpect(status().isOk())
        .andExpect(
            result ->
                assertThat(result.getResponse().getContentAsString())
                    .contains(SchemaConstant.TS_INTERFACE_PREFIX));

    mockMvc
        .perform(get(TestConstant.CATEGORIES_ENDPOINT + ApiEndpointConstant.PATH_SCHEMA_JSON))
        .andExpect(status().isOk())
        .andExpect(header().exists(HttpHeaderConstant.HEADER_TRACE_ID))
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(CommonConstant.CODE_SUCCESS))
        .andExpect(jsonPath("$.data.title").value("Category"));

    mockMvc
        .perform(get(TestConstant.CATEGORIES_ENDPOINT + "-nonexistent-404"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath(TestConstant.JSON_CODE).value(ErrorConstant.ERR_RESOURCE_NOT_FOUND))
        .andExpect(
            result ->
                assertThat(result.getResponse().getContentAsString())
                    .doesNotContain("{0}")
                    .doesNotContain("{1}"));
  }
}
