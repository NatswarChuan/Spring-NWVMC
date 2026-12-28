package io.github.natswarchuan.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.bridge.DynamicWebMvcBridge;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.ValidationMessageSourceBridge;
import lombok.RequiredArgsConstructor;

/**
 * Configuration integrating Jakarta Bean Validation and custom argument resolvers with host WebMvc.
 *
 * <p>Pure Java configuration declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-11-02
 */
@AutoConfigurationBean
@RequiredArgsConstructor
public class ValidationConfig {

  private final ObjectMapper objectMapper;
  private final RuntimeContext runtimeContext;

  /**
   * Registers the dynamic WebMvcConfigurer proxy binding localized validation, argument resolvers,
   * and return value handlers.
   *
   * @return WebMvcConfigurer dynamic proxy instance
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_WEB_MVC_CONFIGURER)
  public Object frameworkWebMvcConfigurer() {
    final Object validator =
        ValidationMessageSourceBridge.createLocalizedValidatorIfAvailable(runtimeContext);
    return DynamicWebMvcBridge.createWebMvcConfigurerProxy(validator, objectMapper);
  }
}
