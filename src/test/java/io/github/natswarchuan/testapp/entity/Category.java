package io.github.natswarchuan.testapp.entity;

import io.github.natswarchuan.common.constant.DatabaseSchemaConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.common.constant.ValidationConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * entity sample in scope test ({@code src/test/java}) de xac minh kha nang
 * nhung library Framework ando a ung dung Spring Boot doc lap.
 * @author NatswarChuan
 */
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(
    name = TestConstant.TABLE_CATEGORIES,
    indexes = {
        @Index(
            name = TestConstant.IDX_CATEGORY_CODE,
            columnList = DatabaseSchemaConstant.COL_CODE,
            unique = true
        )
    }
)
public class Category extends BaseAuditEntity {

  @NotBlank(message = ValidationConstant.MSG_CODE_NOT_BLANK)
  @Size(max = ValidationConstant.MAX_CODE_LENGTH, message = ValidationConstant.MSG_SIZE_EXCEEDED)
  @Column(
      name = DatabaseSchemaConstant.COL_CODE,
      nullable = false,
      unique = true,
      length = ValidationConstant.MAX_CODE_LENGTH
  )
  private String code;

  @NotBlank(message = ValidationConstant.MSG_NAME_NOT_BLANK)
  @Size(max = ValidationConstant.MAX_NAME_LENGTH, message = ValidationConstant.MSG_SIZE_EXCEEDED)
  @Column(
      name = DatabaseSchemaConstant.COL_NAME,
      nullable = false,
      length = ValidationConstant.MAX_NAME_LENGTH
  )
  private String name;

  @Size(
      max = ValidationConstant.MAX_DESCRIPTION_LENGTH,
      message = ValidationConstant.MSG_SIZE_EXCEEDED
  )
  @Column(
      name = DatabaseSchemaConstant.COL_DESCRIPTION,
      length = ValidationConstant.MAX_DESCRIPTION_LENGTH
  )
  private String description;

  @Column(name = DatabaseSchemaConstant.COL_STATUS, nullable = false)
  private String status;

  @com.fasterxml.jackson.annotation.JsonIgnore
  @lombok.Builder.Default
  @jakarta.persistence.OneToMany(mappedBy = "category", fetch = jakarta.persistence.FetchType.EAGER)
  private java.util.List<Product> products = new java.util.ArrayList<>();
}
