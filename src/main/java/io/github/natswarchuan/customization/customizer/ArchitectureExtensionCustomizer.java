package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.ArchitectureCustomizerContextDto;

/**
 * SPI Customizer for Group 7: Architecture &amp; Modularity Extensions.
 *
 * <p>Provides deep interception and configuration hooks for:
 * <ul>
 *   <li>Spring Session, Spring Modulith, Spring HATEOAS,
 *       Spring Restdocs, Spring Shell, and Spring Flo ({@link #customizeArchitectureContext})</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface ArchitectureExtensionCustomizer {

  /**
   * Customizes session management, Modulith boundaries, hypermedia links, CLI prompts, and diagram visualizers.
   *
   * @param contextDto typed architecture context DTO
   */
  default void customizeArchitectureContext(final ArchitectureCustomizerContextDto contextDto) {
    // Default no-op for custom implementations
  }
}

