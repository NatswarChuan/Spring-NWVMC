package io.github.natswarchuan.common.dto;

import java.util.Collections;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * object truyen tai info a moi vian he JPA of entity.
 * @author NatswarChuan
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipMetadataDto {

  private String attributeName;
  private String targetEntityName;
  private String associationType;
  private boolean collectionAssociation;

  @Builder.Default
  private List<String> filterableTargetFields = Collections.emptyList();
}

