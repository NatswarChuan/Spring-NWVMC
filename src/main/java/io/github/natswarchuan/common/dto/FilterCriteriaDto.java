package io.github.natswarchuan.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * object bieu dien a tieu chi loc data dong da is phan tach from Query Parameter.
 *
 * <p>Vi du: parameter {@code category.name.like=Electronics} se is phan tich thanh:
 * <ul>
 *   <li>{@code fieldPath} = {@code "category.name"}</li>
 *   <li>{@code operator} = {@code "like"}</li>
 *   <li>{@code rawValue} = {@code "Electronics"}</li>
 * </ul>
 * @author NatswarChuan
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class FilterCriteriaDto {

  private String fieldPath;
  private String operator;
  private String rawValue;
}

