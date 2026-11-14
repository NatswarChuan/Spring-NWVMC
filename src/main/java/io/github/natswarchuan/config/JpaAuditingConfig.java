package io.github.natswarchuan.config;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

/**
 * Configuration activating JPA auditing for automatic tracking of entity creation and modification.
 *
 * <p>Pure Java configuration declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoConfigurationBean
public class JpaAuditingConfig {

  /**
   * Provides the identity of the current user performing operations on {@code createdBy} and {@code updatedBy} fields.
   *
   * @return an AuditorAware proxy instance returning the authenticated principal name or SYSTEM
   */
  @AutoBean(value = CommonConstant.BEAN_AUDITOR_PROVIDER, targetTypeName = BridgeConstant.CLASS_AUDITOR_AWARE)
  public Object auditorProvider() {
    try {
      final Class<?> auditorInterface = Class.forName(BridgeConstant.CLASS_AUDITOR_AWARE);
      return Proxy.newProxyInstance(
          auditorInterface.getClassLoader(),
          new Class<?>[]{auditorInterface},
          new InvocationHandler() {
            @Override
            public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
              if (Objects.equals(method.getName(), "getCurrentAuditor")) {
                return resolveCurrentAuditor();
              }
              if (Objects.equals(method.getName(), "hashCode")) {
                return System.identityHashCode(proxy);
              }
              if (Objects.equals(method.getName(), "equals")) {
                return proxy == args[0];
              }
              return null;
            }
          }
      );
    } catch (final Exception ex) {
      log.debug("Reflective AuditorAware proxy fallback: {}", ex.getMessage());
      return Optional.of(CommonConstant.SYSTEM_AUDITOR);
    }
  }

  /**
   * Resolves the current authenticated principal name or defaults to SYSTEM.
   *
   * @return Optional containing auditor username
   */
  public Optional<String> resolveCurrentAuditor() {
    if (!SecurityRuntimeBridge.isAuthenticated()) {
      return Optional.of(CommonConstant.SYSTEM_AUDITOR);
    }
    final String principalName = SecurityRuntimeBridge.getCurrentPrincipal();
    if (Objects.isNull(principalName)) {
      return Optional.of(CommonConstant.SYSTEM_AUDITOR);
    }
    if (principalName.isBlank()) {
      return Optional.of(CommonConstant.SYSTEM_AUDITOR);
    }
    return Optional.of(principalName);
  }
}
