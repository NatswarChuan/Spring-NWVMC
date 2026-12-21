package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.controller.AutoAiApi;
import io.github.natswarchuan.core.controller.AutoAnalyticsApi;
import io.github.natswarchuan.core.controller.AutoBatchApi;
import io.github.natswarchuan.core.controller.AutoExportImportApi;
import io.github.natswarchuan.core.controller.AutoKeysetApi;
import io.github.natswarchuan.core.controller.AutoReadApi;
import io.github.natswarchuan.core.controller.AutoSchemaApi;
import io.github.natswarchuan.core.controller.AutoWorkflowApi;
import io.github.natswarchuan.core.controller.AutoWriteApi;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java guard scoping Spring WebMVC standard annotations ({@code @RequestParam},
 * {@code @PathVariable}, {@code @RequestBody}) inside custom resolvers strictly to controllers
 * managed by Spring-NWVMC, preventing interference with plain host {@code @RestController} beans.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class AutoResolverTargetGuardUtil {

  private AutoResolverTargetGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether {@code parameter} belongs to an {@link AutoRestController} or one of the
   * framework capability interfaces.
   *
   * @param parameter host {@code MethodParameter} descriptor
   * @return {@code true} when Spring-NWVMC should resolve standard Spring annotations on it
   */
  public static boolean isNwvmcManagedControllerParameter(final Object parameter) {
    final Class<?> containingClass = MethodParameterReflectionUtil.resolveContainingClass(parameter);
    if (Objects.isNull(containingClass)) {
      return false;
    }
    if (containingClass.isAnnotationPresent(AutoRestController.class)) {
      return true;
    }
    return isAssignableToCapabilityInterface(containingClass);
  }

  /**
   * Returns {@code true} when {@code targetClass} implements any of the composable Auto*Api
   * framework contracts.
   *
   * @param targetClass declaring or containing controller type
   * @return {@code true} when assignable to a capability interface
   */
  public static boolean isAssignableToCapabilityInterface(final Class<?> targetClass) {
    if (isReadOrAnalyticsContract(targetClass)) {
      return true;
    }
    return isWriteOrWorkflowContract(targetClass);
  }

  /** Checks read, keyset, schema, export/import, and AI capability contracts. */
  public static boolean isReadOrAnalyticsContract(final Class<?> targetClass) {
    if (AutoReadApi.class.isAssignableFrom(targetClass)) {
      return true;
    }
    if (AutoKeysetApi.class.isAssignableFrom(targetClass)) {
      return true;
    }
    if (AutoAnalyticsApi.class.isAssignableFrom(targetClass)) {
      return true;
    }
    if (AutoSchemaApi.class.isAssignableFrom(targetClass)) {
      return true;
    }
    if (AutoExportImportApi.class.isAssignableFrom(targetClass)) {
      return true;
    }
    return AutoAiApi.class.isAssignableFrom(targetClass);
  }

  /** Checks write, batch, and workflow capability contracts. */
  public static boolean isWriteOrWorkflowContract(final Class<?> targetClass) {
    if (AutoWriteApi.class.isAssignableFrom(targetClass)) {
      return true;
    }
    if (AutoBatchApi.class.isAssignableFrom(targetClass)) {
      return true;
    }
    return AutoWorkflowApi.class.isAssignableFrom(targetClass);
  }

  /**
   * Emits a diagnostic warning when a parameter relies on reflection name discovery without
   * explicit annotation name and bytecode lacks the javac {@code -parameters} flag.
   *
   * @param discoveredName resolved parameter name from bytecode
   */
  public static void warnIfMissingParametersFlag(final String discoveredName) {
    handleMissingParametersFlag(discoveredName, false);
  }

  /**
   * Warns or fails fast when bytecode lacks javac {@code -parameters} names.
   *
   * @param discoveredName resolved parameter name from bytecode
   * @param failFast {@code true} to throw {@code InvalidConfigurationException} instead of warning
   */
  public static void handleMissingParametersFlag(
      final String discoveredName, final boolean failFast) {
    final boolean missing = isSyntheticOrBlankParameterName(discoveredName);
    if (!missing) {
      return;
    }
    final String safeName = Objects.requireNonNullElse(discoveredName, CommonConstant.EMPTY_STRING);
    if (failFast) {
      throw new io.github.natswarchuan.exception.InvalidConfigurationException(
          io.github.natswarchuan.common.constant.ErrorConstant.ERR_STATE_MACHINE_CONFIG,
          String.format(
              io.github.natswarchuan.common.constant.ErrorConstant.MSG_PARAMETERS_FLAG_FAIL_FAST,
              safeName));
    }
    log.warn(CommonConstant.LOG_MISSING_PARAMETERS_FLAG, safeName);
  }

  /** Checks whether a reflected parameter name is null, blank, or synthetic ({@code arg0}). */
  public static boolean isSyntheticOrBlankParameterName(final String discoveredName) {
    if (Objects.isNull(discoveredName)) {
      return true;
    }
    if (discoveredName.isBlank()) {
      return true;
    }
    return discoveredName.matches(ResolverConstant.REGEX_SYNTHETIC_ARG_NAME);
  }
}
