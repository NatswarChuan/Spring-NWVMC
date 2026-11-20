package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.customization.customizer.SecurityIdentityCustomizer;
import io.github.natswarchuan.customization.dto.SecurityAuthorizationRequestDto;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;

/**
 * Top-level {@link SecurityIdentityCustomizer} test implementation exercising filter-chain hooks,
 * runtime authority augmentation, and custom authorization voting.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
public class SampleTestSecurityIdentityCustomizer implements SecurityIdentityCustomizer {

  private int filterChainHookCount;
  private Object lastCapturedHttpSecurity;

  @Override
  public void customizeSecurityFilterChain(final Object http) {
    this.filterChainHookCount++;
    this.lastCapturedHttpSecurity = http;
  }

  @Override
  public Set<String> augmentSubjectAuthorities(
      final String subject, final Set<String> currentAuthorities) {
    if (!TestSecurityRbacConstant.SUBJECT_ALICE.equals(subject)) {
      return Collections.emptySet();
    }
    final Set<String> augmented = new LinkedHashSet<>();
    if (Objects.nonNull(currentAuthorities)) {
      augmented.addAll(currentAuthorities);
    }
    augmented.add(TestSecurityRbacConstant.PERM_CUSTOM_AUGMENTED);
    return Collections.unmodifiableSet(augmented);
  }

  @Override
  public Boolean evaluateCustomAuthorization(final SecurityAuthorizationRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      return null;
    }
    if (TestSecurityRbacConstant.OP_CUSTOM_GRANT.equals(requestDto.getMethodName())) {
      return Boolean.TRUE;
    }
    if (TestSecurityRbacConstant.OP_CUSTOM_DENY.equals(requestDto.getMethodName())) {
      return Boolean.FALSE;
    }
    return null;
  }
}
