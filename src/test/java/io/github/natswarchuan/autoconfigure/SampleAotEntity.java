package io.github.natswarchuan.autoconfigure;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Standalone top-level JPA entity fixture for {@link NwvmcRuntimeHintsRegistrarTest}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class SampleAotEntity {

  @Id private UUID id;
  private String code;
}
