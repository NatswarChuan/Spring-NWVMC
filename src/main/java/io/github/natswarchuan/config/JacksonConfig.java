package io.github.natswarchuan.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.DateTimeFormatProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Enterprise configuration for {@link ObjectMapper} standardizing ISO-8601 UTC DateTime formatting.
 *
 * <p>Delegates codec setup to {@link ObjectMapperFactoryUtil}, exhaustively covering all 15 Java
 * date/time types across modern JSR-310 and legacy APIs while reading custom patterns from {@link
 * ControllerToApiProperties#getDateTime()}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@AutoConfigurationBean
@RequiredArgsConstructor
public class JacksonConfig {

  private final ControllerToApiProperties frameworkProperties;

  /**
   * Initializes the primary application {@link ObjectMapper} with complete ISO-8601 formatting.
   *
   * @return {@link ObjectMapper} configured with JavaTimeModule and ISO-8601 formatters
   */
  @AutoBean(primary = true)
  public ObjectMapper objectMapper() {
    return ObjectMapperFactoryUtil.configureObjectMapper(
        new ObjectMapper(), resolveDateTimeProperties());
  }

  /**
   * Resolves effective {@link DateTimeFormatProperties} with safe default fallback.
   *
   * @return configured or default DateTimeFormatProperties
   */
  public DateTimeFormatProperties resolveDateTimeProperties() {
    if (Objects.isNull(frameworkProperties)) {
      return new DateTimeFormatProperties();
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return new DateTimeFormatProperties();
    }
    return frameworkProperties.getDateTime();
  }
}
