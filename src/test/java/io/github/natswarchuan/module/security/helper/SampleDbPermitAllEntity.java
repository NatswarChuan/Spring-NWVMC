package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.core.annotation.EntitySecurity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sample entity annotated with {@code permitAll = true} used to verify that explicit database {@code
 * DENY} policy rules override permissive annotations.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@EntitySecurity(permitAll = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleDbPermitAllEntity {

  private String name;
}
