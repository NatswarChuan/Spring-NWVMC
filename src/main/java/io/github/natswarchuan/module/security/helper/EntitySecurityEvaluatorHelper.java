package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.dto.EntitySecurityMetadataDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.module.security.util.EntitySecurityPolicyMergeUtil;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.policy.helper.HumanPolicyRegistryHelper;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper evaluating composed Meta-Annotation {@code @EntitySecurity}, {@code @HumanPolicy},
 * database-driven RBAC, and Spring Security customizer access policies for entities.
 *
 * @author NatswarChuan
 * @version 0.0.3
 */
@Slf4j
@AutoComponent
public final class EntitySecurityEvaluatorHelper {

  private final HumanPolicyRegistryHelper humanPolicyRegistryHelper;
  private final SecurityAuthorityDecisionHelper authorityDecisionHelper;
  private final Map<Class<?>, EntitySecurityMetadataDto> metadataCache = new ConcurrentHashMap<>();

  /**
   * Backward-compatible constructor initializing evaluator with human-policy registry only.
   *
   * @param humanPolicyRegistryHelper policy registry
   */
  public EntitySecurityEvaluatorHelper(final HumanPolicyRegistryHelper humanPolicyRegistryHelper) {
    this(humanPolicyRegistryHelper, new SecurityAuthorityDecisionHelper(null, null));
  }

  /**
   * Container constructor injecting human-policy and dynamic decision helpers.
   *
   * @param humanPolicyRegistryHelper declarative human-policy registry
   * @param authorityDecisionHelper RBAC and customizer evaluation helper
   */
  public EntitySecurityEvaluatorHelper(
      final HumanPolicyRegistryHelper humanPolicyRegistryHelper,
      final SecurityAuthorityDecisionHelper authorityDecisionHelper) {
    this.humanPolicyRegistryHelper = humanPolicyRegistryHelper;
    this.authorityDecisionHelper = resolveDecisionHelper(authorityDecisionHelper);
  }

  /**
   * Direct constructor accepting RBAC provider and customizer registry for standalone tests.
   *
   * @param humanPolicyRegistryHelper declarative human-policy registry
   * @param databaseRbacProviderHelper dynamic database RBAC evaluator
   * @param customizerRegistryHelper security identity customizer registry
   */
  public EntitySecurityEvaluatorHelper(
      final HumanPolicyRegistryHelper humanPolicyRegistryHelper,
      final DynamicDatabaseRbacProviderHelper databaseRbacProviderHelper,
      final SpringEcosystemCustomizerRegistryHelper customizerRegistryHelper) {
    this(
        humanPolicyRegistryHelper,
        new SecurityAuthorityDecisionHelper(databaseRbacProviderHelper, customizerRegistryHelper));
  }

  /**
   * Returns a non-null decision helper when unit tests inject null.
   *
   * @param candidate candidate helper
   * @return resolved {@link SecurityAuthorityDecisionHelper}
   */
  public SecurityAuthorityDecisionHelper resolveDecisionHelper(
      final SecurityAuthorityDecisionHelper candidate) {
    if (Objects.nonNull(candidate)) {
      return candidate;
    }
    return new SecurityAuthorityDecisionHelper(null, null);
  }

  /**
   * Evaluates caller access authority against customizers, DB deny policies, static entity
   * metadata, and dynamic database RBAC rules.
   *
   * @param entityClass target entity class
   * @param methodName invoked controller method name
   * @throws UnauthorizedBusinessException if unauthenticated
   * @throws AccessDeniedBusinessException if unauthorized
   */
  public void evaluateSecurity(final Class<?> entityClass, final String methodName) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    final Boolean customizerVote =
        this.authorityDecisionHelper.evaluateCustomizerVote(entityClass, methodName);
    if (Boolean.FALSE.equals(customizerVote)) {
      validateAuthentication(entityClass.getSimpleName(), methodName);
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), methodName);
    }
    if (Boolean.TRUE.equals(customizerVote)) {
      return;
    }
    final List<String> callerAuthorities = SecurityRuntimeBridge.getCurrentAuthorities();
    if (this.authorityDecisionHelper.hasExplicitDatabaseDeny(
        entityClass, methodName, callerAuthorities)) {
      validateAuthentication(entityClass.getSimpleName(), methodName);
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), methodName);
    }
    evaluateResourcePolicy(entityClass, methodName, callerAuthorities);
  }

  /**
   * Evaluates static metadata, database policies, and default-deny posture for an entity operation.
   *
   * @param entityClass target entity class
   * @param methodName invoked controller method name
   * @param callerAuthorities current caller authority list
   */
  public void evaluateResourcePolicy(
      final Class<?> entityClass,
      final String methodName,
      final List<String> callerAuthorities) {
    final EntitySecurityMetadataDto metadata = getOrComputeSecurityMetadata(entityClass);
    final boolean hasDbPolicy = this.authorityDecisionHelper.hasDatabasePolicy(entityClass, methodName);
    final boolean defaultDeny = this.authorityDecisionHelper.isDefaultDenyActive();
    if (shouldBypassUnsecuredEntity(metadata, hasDbPolicy, defaultDeny)) {
      return;
    }
    final Set<String> combinedRequired =
        this.authorityDecisionHelper.resolveCombinedRequiredAuthorities(
            metadata, entityClass, methodName);
    if (isPermitAllForOperation(metadata, hasDbPolicy, combinedRequired)) {
      return;
    }
    validateAuthentication(entityClass.getSimpleName(), methodName);
    if (combinedRequired.isEmpty()) {
      assertNonEmptyOrAllow(entityClass.getSimpleName(), methodName, defaultDeny);
      return;
    }
    this.authorityDecisionHelper.assertAuthorityMatch(
        callerAuthorities,
        combinedRequired,
        entityClass.getSimpleName() + CommonConstant.COLON_SEPARATOR + methodName);
  }

  /** Delegates operation-aware {@code permitAll} check to {@link EntitySecurityPolicyMergeUtil}. */
  public boolean isPermitAllForOperation(
      final EntitySecurityMetadataDto metadata,
      final boolean hasDbPolicy,
      final Set<String> operationRequiredRoles) {
    return EntitySecurityPolicyMergeUtil.isPermitAllForOperation(
        metadata, hasDbPolicy, operationRequiredRoles);
  }

  /**
   * Checks whether entity access has no static metadata, no DB policy, and no default deny.
   *
   * @param metadata entity security metadata
   * @param hasDbPolicy whether DB rules exist for target
   * @param defaultDeny whether default-deny posture is active
   * @return {@code true} if unsecured entity should be allowed
   */
  public boolean shouldBypassUnsecuredEntity(
      final EntitySecurityMetadataDto metadata,
      final boolean hasDbPolicy,
      final boolean defaultDeny) {
    if (metadata.isHasSecurityAnnotation()) {
      return false;
    }
    if (hasDbPolicy) {
      return false;
    }
    return !defaultDeny;
  }

  /**
   * Checks whether {@code permitAll = true} allows entry when no overriding DB policy exists.
   *
   * @param metadata entity security metadata
   * @param hasDbPolicy whether DB rules exist for target
   * @return {@code true} if access can skip authentication
   */
  public boolean isPermitAllWithoutDbOverride(
      final EntitySecurityMetadataDto metadata, final boolean hasDbPolicy) {
    if (!metadata.isPermitAll()) {
      return false;
    }
    return !hasDbPolicy;
  }

  /**
   * Enforces default-deny when configured on unannotated entities with no policy rules.
   *
   * @param entityName target entity simple name
   * @param methodName invoked controller method name
   * @param defaultDeny whether default-deny posture is active
   */
  public void assertNonEmptyOrAllow(
      final String entityName, final String methodName, final boolean defaultDeny) {
    if (defaultDeny) {
      throw new AccessDeniedBusinessException(entityName, methodName);
    }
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
   * Introspects composed {@link EntitySecurity} or {@link HumanPolicyRegistryHelper} metadata once.
   *
   * @param entityClass target entity class
   * @return {@link EntitySecurityMetadataDto}
   */
  public EntitySecurityMetadataDto computeSecurityMetadata(final Class<?> entityClass) {
    final EntitySecurity security =
        AnnotationReflectionUtil.findAnnotation(entityClass, EntitySecurity.class);
    final EntitySecurityMetadataDto policyMetadata = resolveHumanPolicyMetadata(entityClass);
    if (Objects.nonNull(security)) {
      return EntitySecurityPolicyMergeUtil.mergeSecurityWithPolicy(security, policyMetadata);
    }
    if (Objects.nonNull(policyMetadata)) {
      return policyMetadata;
    }
    return EntitySecurityMetadataDto.builder().hasSecurityAnnotation(false).permitAll(true).build();
  }

  /**
   * Resolves {@link EntitySecurityMetadataDto} from dynamic human-language security policies.
   *
   * @param entityClass target entity class
   * @return resolved metadata DTO or {@code null}
   */
  public EntitySecurityMetadataDto resolveHumanPolicyMetadata(final Class<?> entityClass) {
    if (Objects.isNull(humanPolicyRegistryHelper)) {
      return null;
    }
    final Optional<HumanPolicyDefinitionDto> opt =
        humanPolicyRegistryHelper.resolvePolicy(entityClass);
    if (opt.isEmpty()) {
      return null;
    }
    final HumanPolicyDefinitionDto def = opt.get();
    if (!hasAnyPolicyRoles(def)) {
      return null;
    }
    return EntitySecurityMetadataDto.builder()
        .hasSecurityAnnotation(true)
        .permitAll(false)
        .readRoles(def.getReadRoles().toArray(new String[CommonConstant.ZERO]))
        .writeRoles(def.getWriteRoles().toArray(new String[CommonConstant.ZERO]))
        .deleteRoles(def.getDeleteRoles().toArray(new String[CommonConstant.ZERO]))
        .build();
  }

  /** Delegates non-empty role check to {@link EntitySecurityPolicyMergeUtil}. */
  public boolean hasAnyPolicyRoles(final HumanPolicyDefinitionDto def) {
    return EntitySecurityPolicyMergeUtil.hasAnyPolicyRoles(def);
  }

  /**
   * Validates whether the current request is authenticated.
   *
   * @param entityName target entity simple name
   * @param methodName operation method name
   * @throws UnauthorizedBusinessException if unauthenticated
   */
  public void validateAuthentication(final String entityName, final String methodName) {
    if (!SecurityRuntimeBridge.isAuthenticated()) {
      log.warn(LogConstant.LOG_WARN_UNAUTHENTICATED, entityName, methodName);
      throw new UnauthorizedBusinessException(SecurityConstant.MSG_UNAUTHORIZED);
    }
  }
}
