package io.github.natswarchuan.core.hook;


import io.github.natswarchuan.core.hook.helper.EntityLifecycleHookRegistryHelper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.then;

import io.github.natswarchuan.testapp.entity.Product;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * test unit for {@link EntityLifecycleHookRegistryHelper}.
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class EntityLifecycleHookRegistryHelperTest {

  @Mock
  private EntityLifecycleHook<Product> productHook;

  @Test
  @DisplayName("LifecycleHook: Kich hoat chinh xac the hook truoc and sau when saves entity")
  public void executeHooks_MatchingEntityClass_TriggersLifecycleCallbacks() {
    org.mockito.BDDMockito.given(productHook.getSupportedEntityClass()).willReturn(Product.class);

    final EntityLifecycleHookRegistryHelper registry =
        new EntityLifecycleHookRegistryHelper(List.of(productHook));

    final Product sample = Product.builder().name("Laptop").build();
    final Product updated = Product.builder().name("Laptop Pro").build();

    registry.executeBeforeCreate(Product.class, sample);
    then(productHook).should().beforeCreate(sample);

    registry.executeAfterCreate(Product.class, sample);
    then(productHook).should().afterCreate(sample);

    registry.executeBeforeUpdate(Product.class, sample, updated);
    then(productHook).should().beforeUpdate(sample, updated);

    registry.executeAfterUpdate(Product.class, updated);
    then(productHook).should().afterUpdate(updated);

    registry.executeBeforeDelete(Product.class, updated);
    then(productHook).should().beforeDelete(updated);

    registry.executeAfterDelete(Product.class, updated);
    then(productHook).should().afterDelete(updated);
  }

  @Test
  @DisplayName("LifecycleHook: handles safe when list hook rong")
  public void executeHooks_EmptyHooks_DoesNotThrowException() {
    final EntityLifecycleHookRegistryHelper emptyRegistry = new EntityLifecycleHookRegistryHelper(java.util.Collections.emptyList());
    final Product sample = Product.builder().name("Phone").build();

    emptyRegistry.executeBeforeCreate(Product.class, sample);
    assertThat(sample.getName()).isEqualTo("Phone");
  }
}

