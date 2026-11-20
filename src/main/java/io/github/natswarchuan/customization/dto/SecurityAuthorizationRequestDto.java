package io.github.natswarchuan.customization.dto;

import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Strongly-typed authorization evaluation request passed to {@link
 * io.github.natswarchuan.customization.customizer.SecurityIdentityCustomizer#evaluateCustomAuthorization}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class SecurityAuthorizationRequestDto {

  private Class<?> entityClass;
  private String methodName;
  private String principal;
  private String tenantId;
  private Set<String> authorities;
}
