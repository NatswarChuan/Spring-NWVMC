package io.github.natswarchuan.config.properties;

import lombok.Getter;
import lombok.Setter;

/**
 * Security and developer-experience configuration properties governing the Developer Live Studio
 * UI ({@code /system/studio}), demo token issuance, localization diagnostics, and version banner
 * suppression.
 *
 * <p>Implements strict Secure-by-Default surface area locking: both the Developer Studio UI and
 * unauthenticated demo JWT minting endpoint are disabled ({@code false}) by default in production.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Getter
@Setter
public class DevStudioProperties {

  /**
   * Enables Developer Live Studio web UI at {@code /system/studio}. Disabled ({@code false}) by
   * default to enforce zero attack surface in production deployments.
   */
  private boolean enabled = false;

  /**
   * Enables the interactive demo JWT token endpoint ({@code POST /api/v1/auth/token}) for
   * Swagger UI and Studio testing. Disabled ({@code false}) by default in production.
   */
  private boolean demoTokenEndpointEnabled = false;

  /**
   * Displays active locale, directionality, bundle count, and missing translation key warnings
   * inside {@code /system/studio} to assist localization onboarding during development.
   */
  private boolean showI18nDiagnostics = false;

  /**
   * Suppresses framework version badges and technical identity banners from rendered HTML and
   * error responses (Anti-Fingerprinting, enabled by default).
   */
  private boolean hideFrameworkFingerprint = true;
}
