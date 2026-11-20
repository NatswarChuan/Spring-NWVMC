package io.github.natswarchuan.core.proxy.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EndpointFeatureConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.helper.EndpointFeatureFilterHelper;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.schema.constant.ZodAndClientTestConstant;
import io.github.natswarchuan.module.schema.dto.EntityJsonSchemaDto;
import io.github.natswarchuan.module.schema.helper.SampleStudentEntity;
import io.github.natswarchuan.module.schema.helper.TypeScriptSchemaGeneratorHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for {@link ControllerProxyReadDispatcherHelper} schema dispatch, read classification,
 * and feature filter alignment with {@link io.github.natswarchuan.core.controller.AutoApiReadController}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@ExtendWith(MockitoExtension.class)
public class ControllerProxyReadDispatcherHelperTest {

  @Mock
  private ProxyInvocationDependenciesHelper dependenciesHelper;

  private ControllerProxyReadDispatcherHelper dispatcherHelper;
  private TypeScriptSchemaGeneratorHelper schemaGeneratorHelper;
  private EndpointFeatureFilterHelper featureFilterHelper;

  @BeforeEach
  public void setUp() {
    dispatcherHelper = new ControllerProxyReadDispatcherHelper();
    schemaGeneratorHelper = new TypeScriptSchemaGeneratorHelper();
    featureFilterHelper = new EndpointFeatureFilterHelper();
  }

  @Test
  @DisplayName("Should classify generateTypeScript and getJsonSchema as READ and SCHEMA methods")
  public void shouldClassifySchemaMethodsConsistentWithControllerInterface() {
    assertThat(CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT).isEqualTo("generateTypeScript");
    assertThat(CommonConstant.METHOD_GET_SCHEMA_JSON).isEqualTo("getJsonSchema");
    assertThat(EndpointFeatureConstant.METHOD_GET_SCHEMA_TYPESCRIPT)
        .isEqualTo("generateTypeScript");
    assertThat(EndpointFeatureConstant.METHOD_GET_SCHEMA_JSON).isEqualTo("getJsonSchema");

    assertThat(ControllerProxyObjectUtil.isReadMethod(CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT))
        .isTrue();
    assertThat(ControllerProxyObjectUtil.isReadMethod(CommonConstant.METHOD_GET_SCHEMA_JSON))
        .isTrue();
    assertThat(SecurityConstant.READ_OPERATIONS)
        .contains(CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT)
        .contains(CommonConstant.METHOD_GET_SCHEMA_JSON);
    assertThat(featureFilterHelper.isSchemaMethod(CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT))
        .isTrue();
    assertThat(featureFilterHelper.isSchemaMethod(CommonConstant.METHOD_GET_SCHEMA_JSON))
        .isTrue();
  }

  @Test
  @DisplayName("Should dispatch generateTypeScript to TypeScriptSchemaGeneratorHelper")
  public void shouldDispatchGenerateTypeScript() {
    when(dependenciesHelper.getSchemaGeneratorHelper()).thenReturn(schemaGeneratorHelper);

    final String[] emptyArgs = new String[CommonConstant.ZERO];
    ControllerProxyObjectUtil.bindInvocationArgs(emptyArgs);
    final ApiResponse<?> response;
    try {
      response =
          (ApiResponse<?>)
              dispatcherHelper.dispatchRead(
                  SampleStudentEntity.class,
                  CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT,
                  dependenciesHelper);
    } finally {
      ControllerProxyObjectUtil.clearInvocationArgs();
    }

    assertThat(response).isNotNull();
    assertThat(response.getData()).isInstanceOf(String.class);
    assertThat(String.valueOf(response.getData()))
        .contains("export interface SampleStudentEntity");
  }

  @Test
  @DisplayName("Should dispatch getJsonSchema to TypeScriptSchemaGeneratorHelper")
  public void shouldDispatchGetJsonSchema() {
    when(dependenciesHelper.getSchemaGeneratorHelper()).thenReturn(schemaGeneratorHelper);

    final String[] emptyArgs = new String[CommonConstant.ZERO];
    ControllerProxyObjectUtil.bindInvocationArgs(emptyArgs);
    final ApiResponse<?> response;
    try {
      response =
          (ApiResponse<?>)
              dispatcherHelper.dispatchRead(
                  SampleStudentEntity.class,
                  CommonConstant.METHOD_GET_SCHEMA_JSON,
                  dependenciesHelper);
    } finally {
      ControllerProxyObjectUtil.clearInvocationArgs();
    }

    assertThat(response).isNotNull();
    assertThat(response.getData()).isInstanceOf(EntityJsonSchemaDto.class);
    final EntityJsonSchemaDto dto = (EntityJsonSchemaDto) response.getData();
    assertThat(dto.getTitle()).isEqualTo("SampleStudentEntity");
    assertThat(dto.getProperties()).containsKey("studentName");
  }

  @Test
  @DisplayName("Should classify and dispatch generateZodSchema and generateTypedApiClient")
  public void shouldDispatchZodAndTypedClientEndpoints() {
    when(dependenciesHelper.getSchemaGeneratorHelper()).thenReturn(schemaGeneratorHelper);
    assertThat(featureFilterHelper.isSchemaMethod(CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT))
        .isTrue();
    assertThat(featureFilterHelper.isSchemaMethod(CommonConstant.METHOD_GET_SCHEMA_ZOD)).isTrue();
    assertThat(featureFilterHelper.isSchemaMethod(CommonConstant.METHOD_GET_SCHEMA_CLIENT))
        .isTrue();

    final String[] emptyArgs = new String[CommonConstant.ZERO];
    ControllerProxyObjectUtil.bindInvocationArgs(emptyArgs);
    final ApiResponse<?> zodResponse;
    final ApiResponse<?> clientResponse;
    try {
      zodResponse =
          (ApiResponse<?>)
              dispatcherHelper.dispatchRead(
                  SampleStudentEntity.class,
                  CommonConstant.METHOD_GET_SCHEMA_ZOD,
                  dependenciesHelper);
      clientResponse =
          (ApiResponse<?>)
              dispatcherHelper.dispatchRead(
                  SampleStudentEntity.class,
                  CommonConstant.METHOD_GET_SCHEMA_CLIENT,
                  dependenciesHelper);
    } finally {
      ControllerProxyObjectUtil.clearInvocationArgs();
    }
    assertThat(String.valueOf(zodResponse.getData()))
        .contains(ZodAndClientTestConstant.EXPECTED_STUDENT_ZOD_EXPORT);
    assertThat(String.valueOf(clientResponse.getData()))
        .contains(ZodAndClientTestConstant.EXPECTED_STUDENT_CLIENT_EXPORT);
  }
}
