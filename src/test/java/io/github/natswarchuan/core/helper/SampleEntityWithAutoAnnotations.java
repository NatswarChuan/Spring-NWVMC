package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.natswarchuan.exception.BusinessRuleViolationException;
import io.github.natswarchuan.core.annotation.AutoCode;
import io.github.natswarchuan.core.annotation.AutoSlug;
import io.github.natswarchuan.core.annotation.ComputedField;
import io.github.natswarchuan.core.annotation.StateMachine;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleEntityWithAutoAnnotations {
  @AutoCode(prefix = "ORD-")
  public String orderCode;

  public String productName;

  @AutoSlug(sourceField = "productName")
  public String slug;

  public String unitPrice;
  public String quantity;

  @ComputedField(operation = "MULTIPLY", sourceFields = {"unitPrice", "quantity"})
  public BigDecimal subTotal;

  @StateMachine(
      initial = "DRAFT",
      transitions = {"DRAFT:SUBMITTED,CANCELLED", "SUBMITTED:APPROVED,REJECTED"},
      deletableStates = {"DRAFT", "CANCELLED"}
  )
  public String status;
}
