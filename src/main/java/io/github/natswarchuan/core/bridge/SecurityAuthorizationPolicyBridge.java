package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.ReflectiveInvocationRequestDto;

/**
 * Pure Java reflection bridge configuring Spring Security {@code authorizeHttpRequests} public
 * allowlists and authenticated catch-all matcher rules.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class SecurityAuthorizationPolicyBridge {

  private SecurityAuthorizationPolicyBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Configures public permit-all routes and requires authentication on remaining endpoints. */
  public static void configureAuthorizedRequestsReflectively(
      final Object http, final Class<?> customizerClass, final boolean studioEnabled)
      throws Exception {
    final boolean requireAuth =
        SecurityExposurePolicyBridge.resolveRequireAuthenticatedApiPaths(http);
    final String[] publicPaths =
        SecurityExposurePolicyBridge.resolvePublicPaths(studioEnabled, requireAuth);
    final Object authCustomizer =
        SecurityFilterChainBridge.createCustomizerProxy(
            customizerClass, auth -> configureAuthorizedMatcherRules(auth, publicPaths));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_AUTHORIZE_HTTP_REQUESTS)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {authCustomizer})
            .build());
  }

  /** Binds public {@code requestMatchers(...).permitAll()} rules followed by authenticated. */
  public static void configureAuthorizedMatcherRules(
      final Object auth, final String[] publicPaths) throws Exception {
    final Object matcherUrl =
        SecurityFilterChainBridge.invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(auth)
                .methodName(CommonConstant.STR_REQUEST_MATCHERS)
                .paramTypes(new Class<?>[] {String[].class})
                .args(new Object[] {publicPaths})
                .build());
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(matcherUrl)
            .methodName(CommonConstant.STR_PERMIT_ALL)
            .paramTypes(new Class<?>[CommonConstant.ZERO])
            .build());
    final Object anyReq =
        SecurityFilterChainBridge.invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(auth)
                .methodName(CommonConstant.STR_ANY_REQUEST)
                .paramTypes(new Class<?>[CommonConstant.ZERO])
                .build());
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(anyReq)
            .methodName(CommonConstant.STR_AUTHENTICATED)
            .paramTypes(new Class<?>[CommonConstant.ZERO])
            .build());
  }
}
