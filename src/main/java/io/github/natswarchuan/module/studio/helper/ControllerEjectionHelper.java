package io.github.natswarchuan.module.studio.helper;

import io.github.natswarchuan.common.constant.EscapeHatchConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.studio.dto.EjectedCodeBundleDto;
import io.github.natswarchuan.module.studio.util.ControllerEjectionGeneratorUtil;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise Helper coordinating discovery of registered {@code @AutoRestController} entity graphs
 * and delegating standard Spring Boot Code Ejection to {@link ControllerEjectionGeneratorUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class ControllerEjectionHelper {

  private final DevStudioRegistryHelper studioRegistryHelper;
  private final EntityMetadataIntrospectorHelper metadataIntrospectorHelper;

  /**
   * Resolves an entity class matching {@code targetName} and produces its ejected Spring Boot code
   * bundle.
   *
   * @param targetName entity simple name or controller name (case-insensitive)
   * @return generated {@link EjectedCodeBundleDto} containing 5 standalone Java files
   */
  public EjectedCodeBundleDto ejectControllerByName(final String targetName) {
    if (Objects.isNull(targetName)) {
      throw new BaseBusinessException(
          StandardHttpStatus.BAD_REQUEST,
          EscapeHatchConstant.ERR_EJECT_CONTROLLER_REQUIRED,
          String.format(EscapeHatchConstant.MSG_EJECT_CONTROLLER_REQUIRED, targetName));
    }
    final String cleanTarget = targetName.trim();
    if (cleanTarget.isEmpty()) {
      throw new BaseBusinessException(
          StandardHttpStatus.BAD_REQUEST,
          EscapeHatchConstant.ERR_EJECT_CONTROLLER_REQUIRED,
          String.format(EscapeHatchConstant.MSG_EJECT_CONTROLLER_REQUIRED, targetName));
    }
    log.info(EscapeHatchConstant.LOG_START_EJECT, cleanTarget);
    final Class<?> entityClass = resolveTargetEntityClass(cleanTarget);
    final String basePath = resolveRegisteredBasePath(entityClass.getSimpleName());
    final EjectedCodeBundleDto bundle =
        ControllerEjectionGeneratorUtil.generateEjectedBundle(entityClass, basePath, null);
    log.info(
        EscapeHatchConstant.LOG_FINISH_EJECT,
        bundle.getEntityName(),
        bundle.getGeneratedFiles().size());
    return bundle;
  }

  /**
   * Resolves the JPA entity class from registered entities or metadata introspection.
   *
   * @param cleanTarget trimmed entity or controller identifier
   * @return resolved entity {@link Class}
   */
  public Class<?> resolveTargetEntityClass(final String cleanTarget) {
    final Class<?> resolved = metadataIntrospectorHelper.resolveEntityClassByName(cleanTarget);
    if (Objects.nonNull(resolved)) {
      return resolved;
    }
    throw new BaseBusinessException(
        StandardHttpStatus.NOT_FOUND,
        EscapeHatchConstant.ERR_EJECT_CONTROLLER_REQUIRED,
        String.format(EscapeHatchConstant.MSG_EJECT_CONTROLLER_REQUIRED, cleanTarget));
  }

  /**
   * Resolves the registered HTTP base URI path for an entity from {@link DevStudioRegistryHelper}.
   *
   * @param entitySimpleName entity simple name
   * @return registered URI base path or kebab-case default
   */
  public String resolveRegisteredBasePath(final String entitySimpleName) {
    final Map<String, String> entries = studioRegistryHelper.getRegisteredControllers();
    for (final Map.Entry<String, String> entry : entries.entrySet()) {
      if (entitySimpleName.equalsIgnoreCase(entry.getValue())) {
        return entry.getKey();
      }
    }
    return NamingConventionUtil.toPluralKebabCase(entitySimpleName);
  }
}
