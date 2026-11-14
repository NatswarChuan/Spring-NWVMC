package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.dto.EntitySecurityMetadataDto;
import io.github.natswarchuan.exception.custom.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.custom.UnauthorizedBusinessException;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.core.policy.HumanPolicyRegistryHelper;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import java.util.List;

/**
 * Helper evaluating dynamic role-based access control (RBAC) permissions for entities and controller proxies.
 *
 * <p>Integrates {@link EntitySecurity} annotations with declarative human-language business policies.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
public final class EntitySecurityEvaluatorHelper {

  private final HumanPolicyRegistryHelper humanPolicyRegistryHelper;
  private final Map<Class<?>, EntitySecurityMetadataDto> metadataCache = new ConcurrentHashMap<>();

  /**
   * Primary constructor with injected policy registry.
   *
   * @param humanPolicyRegistryHelper policy registry
   */
  public EntitySecurityEvaluatorHelper(
      final HumanPolicyRegistryHelper humanPolicyRegistryHelper) {
    this.humanPolicyRegistryHelper = humanPolicyRegistryHelper;
  }

  private static final Set<String> READ_OPERATIONS = Set.of(
      CommonConstant.METHOD_GET_BY_ID,
      CommonConstant.METHOD_GET_PAGE,
      CommonConstant.METHOD_GET_KEYSET_PAGE,
      CommonConstant.METHOD_GET_ALL,
      CommonConstant.METHOD_COUNT,
      CommonConstant.METHOD_EXISTS,
      CommonConstant.METHOD_AGGREGATE,
      CommonConstant.METHOD_GET_DISTINCT,
      CommonConstant.METHOD_GET_TOP,
      CommonConstant.METHOD_GET_METADATA,
      CommonConstant.METHOD_GROUP_BY_ANALYTICS,
      CommonConstant.METHOD_EXPORT_CSV
  );

  private static final Set<String> DELETE_OPERATIONS = Set.of(
      CommonConstant.METHOD_DELETE_BY_ID,
      CommonConstant.METHOD_DELETE_BATCH
  );

  /**
   * Evaluates user access authority against entity and operation permissions using cached metadata.
   *
   * @param entityClass the target entity class
   * @param methodName the controller method name being invoked
   * @throws UnauthorizedBusinessException if the user is unauthenticated
   * @throws AccessDeniedBusinessException if the user lacks required roles
   */
  public void evaluateSecurity(final Class<?> entityClass, final String methodName) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    final EntitySecurityMetadataDto metadata = getOrComputeSecurityMetadata(entityClass);
    if (!metadata.isHasSecurityAnnotation()) {
      return;
    }
    if (metadata.isPermitAll()) {
      return;
    }

    final boolean isDelete = DELETE_OPERATIONS.contains(methodName);
    final boolean isRead = READ_OPERATIONS.contains(methodName);
    final String[] requiredRoles = metadata.resolveRolesForMethod(methodName, isRead, isDelete);

    validateAuthentication(entityClass.getSimpleName(), methodName);
    validateUserRoles(requiredRoles, entityClass.getSimpleName(), methodName);
  }

  /**
   * Retrieves or computes entity security metadata descriptors from local cache.
   *
   * @param entityClass target entity class
   * @return {@link EntitySecurityMetadataDto}
   */
  public EntitySecurityMetadataDto getOrComputeSecurityMetadata(final Class<?> entityClass) {
    return metadataCache.computeIfAbsent(entityClass, this::computeSecurityMetadata);
  }

  /**
   * Introspects static {@link EntitySecurity} annotations once and builds immutable metadata.
   *
   * @param entityClass target entity class
   * @return {@link EntitySecurityMetadataDto}
   */
  public EntitySecurityMetadataDto computeSecurityMetadata(final Class<?> entityClass) {
    final EntitySecurity security = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.nonNull(security)) {
      return EntitySecurityMetadataDto.builder()
          .hasSecurityAnnotation(true)
          .permitAll(security.permitAll())
          .readRoles(security.readRoles())
          .writeRoles(security.writeRoles())
          .deleteRoles(security.deleteRoles())
          .build();
    }
    if (Objects.nonNull(humanPolicyRegistryHelper)) {
      final Optional<HumanPolicyDefinitionDto> opt = humanPolicyRegistryHelper.resolvePolicy(entityClass);
      if (opt.isPresent()) {
        final HumanPolicyDefinitionDto def = opt.get();
        final boolean hasRoles = !def.getReadRoles().isEmpty() || !def.getWriteRoles().isEmpty() || !def.getDeleteRoles().isEmpty();
        if (hasRoles) {
          return EntitySecurityMetadataDto.builder()
              .hasSecurityAnnotation(true)
              .permitAll(false)
              .readRoles(def.getReadRoles().toArray(new String[0]))
              .writeRoles(def.getWriteRoles().toArray(new String[0]))
              .deleteRoles(def.getDeleteRoles().toArray(new String[0]))
              .build();
        }
      }
    }
    return EntitySecurityMetadataDto.builder()
        .hasSecurityAnnotation(false)
        .permitAll(true)
        .build();
  }

  /**
   * Resolves the array of required roles based on operation type (read, write, or delete).
   *
   * @param security the {@link EntitySecurity} annotation
   * @param methodName the operation method name
   * @return the array of required roles
   */
  public String[] resolveRequiredRoles(final EntitySecurity security, final String methodName) {
    if (DELETE_OPERATIONS.contains(methodName)) {
      return security.deleteRoles();
    }
    if (READ_OPERATIONS.contains(methodName)) {
      return security.readRoles();
    }
    return security.writeRoles();
  }

  /**
   * Validates whether the current request is authenticated.
   *
   * @param entityName the target entity simple name
   * @param methodName the operation method name
   * @throws UnauthorizedBusinessException if the principal is unauthenticated
   */
  public void validateAuthentication(
      final String entityName,
      final String methodName) {
    if (!SecurityRuntimeBridge.isAuthenticated()) {
      log.warn(LogConstant.LOG_WARN_UNAUTHENTICATED, entityName, methodName);
      throw new UnauthorizedBusinessException(SecurityConstant.MSG_UNAUTHORIZED);
    }
  }

  /**
   * Validates user roles against required roles using SecurityRuntimeBridge.
   *
   * @param requiredRoles array of required roles
   * @param entityName entity name
   * @param methodName method name
   */
  public void validateUserRoles(
      final String[] requiredRoles,
      final String entityName,
      final String methodName) {
    if (Objects.isNull(requiredRoles)) {
      return;
    }
    if (requiredRoles.length == CommonConstant.ZERO) {
      return;
    }

    final List<String> authorities = SecurityRuntimeBridge.getCurrentAuthorities();
    final boolean hasRole = matchAnyRole(authorities, requiredRoles);

    if (!hasRole) {
      log.warn(
          LogConstant.LOG_WARN_ACCESS_DENIED,
          SecurityRuntimeBridge.getCurrentPrincipal(),
          entityName,
          methodName,
          String.join(CommonConstant.COMMA_SEPARATOR, requiredRoles)
      );
      throw new AccessDeniedBusinessException(entityName, methodName);
    }
  }

  /**
   * Matches authorities list against required roles.
   *
   * @param authorities user granted authorities
   * @param requiredRoles list of required roles
   * @return true if matching role found
   */
  public boolean matchAnyRole(
      final List<String> authorities,
      final String[] requiredRoles) {
    if (Objects.isNull(authorities)) {
      return false;
    }
    for (final String requiredRole : requiredRoles) {
      if (authorities.contains(requiredRole)) {
        return true;
      }
    }
    return false;
  }
}

