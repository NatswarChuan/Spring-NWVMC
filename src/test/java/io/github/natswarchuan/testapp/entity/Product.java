package io.github.natswarchuan.testapp.entity;

import io.github.natswarchuan.common.constant.DatabaseSchemaConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.common.constant.ValidationConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * entity product sample in scope test ({@code src/test/java}) contains lien ket
 * vian he {@link ManyToOne} toi {@link Category}.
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
    name = TestConstant.TABLE_PRODUCTS,
    indexes = {
        @Index(
            name = TestConstant.IDX_PRODUCT_SKU,
            columnList = TestConstant.COL_SKU,
            unique = true
        ),
        @Index(
            name = TestConstant.IDX_PRODUCT_CATEGORY,
            columnList = TestConstant.COL_CATEGORY_ID
        )
    }
)
public class Product extends BaseAuditEntity {

  @NotBlank(message = ValidationConstant.MSG_CODE_NOT_BLANK)
  @Size(max = ValidationConstant.MAX_CODE_LENGTH, message = ValidationConstant.MSG_SIZE_EXCEEDED)
  @Column(
      name = TestConstant.COL_SKU,
      nullable = false,
      unique = true,
      length = ValidationConstant.MAX_CODE_LENGTH
  )
  private String sku;

  @NotBlank(message = ValidationConstant.MSG_NAME_NOT_BLANK)
  @Size(max = ValidationConstant.MAX_NAME_LENGTH, message = ValidationConstant.MSG_SIZE_EXCEEDED)
  @Column(
      name = DatabaseSchemaConstant.COL_NAME,
      nullable = false,
      length = ValidationConstant.MAX_NAME_LENGTH
  )
  private String name;

  @NotNull(message = ValidationConstant.MSG_VALUE_POSITIVE_OR_ZERO)
  @PositiveOrZero(message = ValidationConstant.MSG_VALUE_POSITIVE_OR_ZERO)
  @Column(
      name = TestConstant.COL_PRICE,
      nullable = false,
      precision = ValidationConstant.DECIMAL_PRECISION,
      scale = ValidationConstant.DECIMAL_SCALE
  )
  private BigDecimal price;

  @NotNull(message = ValidationConstant.MSG_VALUE_POSITIVE_OR_ZERO)
  @PositiveOrZero(message = ValidationConstant.MSG_VALUE_POSITIVE_OR_ZERO)
  @Column(name = TestConstant.COL_STOCK_QUANTITY, nullable = false)
  private Integer stockQuantity;

  @Column(name = DatabaseSchemaConstant.COL_STATUS, nullable = false)
  private String status;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = TestConstant.COL_CATEGORY_ID)
  private Category category;
}
