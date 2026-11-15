package io.github.natswarchuan.module.graphql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import io.github.natswarchuan.core.helper.DynamicSchemaProjectionHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.graphql.controller.GraphQLDynamicApiController;
import io.github.natswarchuan.module.graphql.dto.GraphQLRequestDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLResponseDto;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLExecutionHelper;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLSchemaGeneratorHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public class MockItem {
  private UUID id;
  private String name;
  private BigDecimal price;

  public UUID getId() { return id; }
  public void setId(UUID id) { this.id = id; }
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }
  public BigDecimal getPrice() { return price; }
  public void setPrice(BigDecimal price) { this.price = price; }
}
