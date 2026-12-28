package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.PlatformAiCustomizerContextDto;

/**
 * Pure Java SPI Customizer for Group 2: Core Platform &amp; Generative AI.
 *
 * <p>Provides deep interception and configuration hooks for platform bootstrap and AI engines.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface PlatformAiCustomizer {

  default void customizeSpringBootApplication(final Object builder) {
    // Default no-op
  }

  default void customizePlatformAiContext(final PlatformAiCustomizerContextDto contextDto) {
    // Default no-op
  }
}
