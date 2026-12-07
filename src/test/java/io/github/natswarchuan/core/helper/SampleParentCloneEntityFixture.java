package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Top-level mapped superclass test fixture verifying hierarchy field copy during entity cloning.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class SampleParentCloneEntityFixture extends BaseAuditEntity {

  private String inheritedCategory;
}
