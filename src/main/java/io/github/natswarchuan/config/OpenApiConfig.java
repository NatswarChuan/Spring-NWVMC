package io.github.natswarchuan.config;


import io.github.natswarchuan.common.util.FrameworkVersionUtil;
import io.github.natswarchuan.common.util.OpenApiDynamicPathsUtil;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/**
 * Configuration for automated OpenAPI 3.0 specification and Swagger UI documentation.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-02
 */
@AutoConfigurationBean
public class OpenApiConfig {

  /**
   * Initializes the {@link OpenAPI} specification metadata.
   *
   * @return the configured {@link OpenAPI} object for Swagger UI documentation
   */
  @AutoBean(primary = true)
  public OpenAPI customOpenApi() {
    final Info apiInfo =
        new Info()
            .title(OpenApiConstant.API_TITLE)
            .version(FrameworkVersionUtil.resolveVersion())
            .description(OpenApiConstant.API_DESCRIPTION);
    final OpenAPI openApi = new OpenAPI().info(apiInfo);
    OpenApiDynamicPathsUtil.enrichOpenApiSpecification(openApi);
    return openApi;
  }
}
