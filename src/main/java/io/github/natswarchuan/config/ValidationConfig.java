package io.github.natswarchuan.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.bridge.DynamicWebMvcBridge;
import lombok.RequiredArgsConstructor;

/**
 * Configuration integrating Jakarta Bean Validation and custom argument resolvers with host WebMvc.
 *
 * <p>Pure Java configuration declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@AutoConfigurationBean
@RequiredArgsConstructor
public class ValidationConfig {

  private final ObjectMapper objectMapper;

  /**
   * Registers the dynamic WebMvcConfigurer proxy binding framework argument resolvers and return value handlers.
   *
   * @return WebMvcConfigurer dynamic proxy instance
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_WEB_MVC_CONFIGURER)
  public Object frameworkWebMvcConfigurer() {
    return DynamicWebMvcBridge.createWebMvcConfigurerProxy(null, objectMapper);
  }
}
