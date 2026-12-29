package io.github.natswarchuan.module.security.dto;

import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable Builder DTO encapsulating claims required to mint a signed JWT token.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class JwtTokenIssueRequestDto {

  /** Principal username claim. */
  private String username;

  /** Unique user UUIDv7 identifier claim. */
  private String userId;

  /** Granted role authorities embedded in the token. */
  private Set<String> roles;

  /** Optional authoritative tenant identifier embedded as {@code tenantId}. */
  private String tenantId;
}
