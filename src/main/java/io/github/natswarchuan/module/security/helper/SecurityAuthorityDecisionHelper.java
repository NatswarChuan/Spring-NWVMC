package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.EntitySecurityMetadataDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.proxy.util.ControllerDtoContractUtil;
import io.github.natswarchuan.customization.dto.SecurityAuthorizationRequestDto;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.util.ControllerOperationVerbUtil;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper evaluating customizer authorization votes, dynamic DB RBAC rules, combined required
 * authorities, and access assertions for entity operations.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class SecurityAuthorityDecisionHelper {

  private final DynamicDatabaseRbacProviderHelper databaseRbacProviderHelper;
  private final SpringEcosystemCustomizerRegistryHelper customizerRegistryHelper;

  /**
   * Invokes registered {@link SpringEcosystemCustomizerRegistryHelper} voters.
   *
   * @param entityClass target entity class
   * @param methodName invoked controller method name
   * @return vote result or {@code null} when abstaining
   */
  public Boolean evaluateCustomizerVote(final Class<?> entityClass, final String methodName) {
    if (Objects.isNull(this.customizerRegistryHelper)) {
      return null;
    }
    final SecurityAuthorizationRequestDto req =
        SecurityAuthorizationRequestDto.builder()
            .entityClass(entityClass)
            .methodName(methodName)
            .principal(SecurityRuntimeBridge.getCurrentPrincipal())
            .tenantId(TenantContextHolder.getTenantId())
            .authorities(new LinkedHashSet<>(SecurityRuntimeBridge.getCurrentAuthorities()))
            .build();
    return this.customizerRegistryHelper.evaluateCustomAuthorization(req);
  }

  /**
   * Delegates explicit {@code DENY} policy evaluation to {@link DynamicDatabaseRbacProviderHelper}.
   *
   * @param entityClass target entity class
   * @param methodName invoked method name
   * @param callerAuthorities active caller authorities
   * @return {@code true} if blocked
   */
  public boolean hasExplicitDatabaseDeny(
      final Class<?> entityClass,
      final String methodName,
      final List<String> callerAuthorities) {
    if (Objects.isNull(this.databaseRbacProviderHelper)) {
      return false;
    }
    return this.databaseRbacProviderHelper.hasExplicitPolicyDeny(
        entityClass, methodName, callerAuthorities);
  }

  /**
   * Checks whether dynamic DB RBAC declares policies or permissions targeting this entity method.
   *
   * @param entityClass target entity class
   * @param methodName invoked method name
   * @return {@code true} when DB rules apply
   */
  public boolean hasDatabasePolicy(final Class<?> entityClass, final String methodName) {
    if (Objects.isNull(this.databaseRbacProviderHelper)) {
      return false;
    }
    return this.databaseRbacProviderHelper.hasDatabasePolicyForResource(entityClass, methodName);
  }

  /**
   * Returns whether unannotated entities default to deny.
   *
   * @return {@code true} when enabled
   */
  public boolean isDefaultDenyActive() {
    if (Objects.isNull(this.databaseRbacProviderHelper)) {
      return false;
    }
    return this.databaseRbacProviderHelper.isDefaultDenyUnannotatedEntities();
  }

  /**
   * Merges static roles, annotation permissions, and dynamic DB required authorities.
   *
   * @param metadata cached static security metadata
   * @param entityClass target entity class
   * @param methodName invoked method name
   * @return union of accepted role and permission codes
   */
  public Set<String> resolveCombinedRequiredAuthorities(
      final EntitySecurityMetadataDto metadata,
      final Class<?> entityClass,
      final String methodName) {
    final Method activeMethod = ControllerDtoContractUtil.resolveActiveInvokedMethod();
    final boolean isDelete =
        ControllerOperationVerbUtil.isDeleteOperation(activeMethod, methodName);
    final boolean isRead = ControllerOperationVerbUtil.isReadOperation(activeMethod, methodName);
    final Set<String> required = new LinkedHashSet<>();
    addNonNullTokens(required, metadata.resolveRolesForMethod(methodName, isRead, isDelete));
    addNonNullTokens(required, metadata.getPermissions());
    if (Objects.nonNull(this.databaseRbacProviderHelper)) {
      required.addAll(
          this.databaseRbacProviderHelper.resolveDatabaseRequiredAuthorities(
              entityClass, methodName));
    }
    return Collections.unmodifiableSet(required);
  }

  /**
   * Appends non-null tokens from an optional array into a destination set.
   *
   * @param target destination set
   * @param tokens source token array
   */
  public void addNonNullTokens(final Set<String> target, final String[] tokens) {
    if (Objects.isNull(tokens)) {
      return;
    }
    for (final String token : tokens) {
      if (Objects.nonNull(token)) {
        target.add(token);
      }
    }
  }

  /**
   * Verifies that caller authorities intersect the combined required authority set.
   *
   * @param authorities active caller authorities
   * @param required required role/permission set
   * @param targetKey composite entity:method descriptor
   */
  public void assertAuthorityMatch(
      final List<String> authorities, final Set<String> required, final String targetKey) {
    if (hasNormalizedAuthorityMatch(authorities, required)) {
      return;
    }
    final int sep = targetKey.indexOf(CommonConstant.COLON_SEPARATOR);
    final String entityName = targetKey.substring(CommonConstant.ZERO, sep);
    final String methodName = targetKey.substring(sep + CommonConstant.ONE);
    log.warn(
        LogConstant.LOG_WARN_ACCESS_DENIED,
        SecurityRuntimeBridge.getCurrentPrincipal(),
        entityName,
        methodName,
        String.join(CommonConstant.COMMA_SEPARATOR, required));
    throw new AccessDeniedBusinessException(entityName, methodName);
  }

  /** Matches required authorities against caller tokens with {@code ROLE_} prefix normalization. */
  public boolean hasNormalizedAuthorityMatch(
      final List<String> authorities, final Set<String> required) {
    if (Objects.isNull(authorities)) {
      return false;
    }
    for (final String allowed : required) {
      if (isTokenMatched(authorities, allowed)) {
        return true;
      }
    }
    return false;
  }

  /** Returns {@code true} when {@code allowed} matches exact or {@code ROLE_}-normalized entry. */
  public boolean isTokenMatched(final List<String> authorities, final String allowed) {
    if (Objects.isNull(allowed)) {
      return false;
    }
    if (authorities.contains(allowed)) {
      return true;
    }
    if (allowed.startsWith(DatabaseRbacConstant.ROLE_PREFIX)) {
      final String bare = allowed.substring(DatabaseRbacConstant.ROLE_PREFIX.length());
      return authorities.contains(bare);
    }
    return authorities.contains(DatabaseRbacConstant.ROLE_PREFIX + allowed);
  }
}
