package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.EnableNestedSubResource;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnableNestedSubResource
@AutoRestController(disabledEndpoints = {"navigateSubResources"})
public interface SubResourceExplicitlyDisabledController {
  void navigateSubResources();
}
