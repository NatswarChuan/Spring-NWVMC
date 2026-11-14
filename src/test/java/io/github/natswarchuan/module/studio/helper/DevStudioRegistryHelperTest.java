package io.github.natswarchuan.module.studio.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying DevStudioRegistryHelper functionality.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DevStudioRegistryHelperTest {

  private DevStudioRegistryHelper registryHelper;

  @BeforeEach
  void setUp() {
    registryHelper = new DevStudioRegistryHelper();
  }

  @Test
  @DisplayName("Should register controller and return unmodifiable map")
  void shouldRegisterController() {
    registryHelper.registerController("/api/v1/students", "Student");
    registryHelper.registerController("/api/v1/courses", "Course");

    final Map<String, String> registered = registryHelper.getRegisteredControllers();
    assertThat(registered).hasSize(2);
    assertThat(registered.get("/api/v1/students")).isEqualTo("Student");
    assertThat(registered.get("/api/v1/courses")).isEqualTo("Course");

    assertThatThrownBy(() -> registered.put("/api/v1/grades", "Grade"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should ignore null registration parameters")
  void shouldIgnoreNullRegistration() {
    registryHelper.registerController(null, "Student");
    registryHelper.registerController("/api/v1/courses", null);

    final Map<String, String> registered = registryHelper.getRegisteredControllers();
    assertThat(registered).isEmpty();
  }
}

