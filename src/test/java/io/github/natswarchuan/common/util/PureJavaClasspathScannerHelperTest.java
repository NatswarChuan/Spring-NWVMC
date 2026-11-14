package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PureJavaClasspathScannerHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public class PureJavaClasspathScannerHelperTest {

  /**
   * Verifies that annotated concrete classes are discovered accurately while interfaces are
   * excluded.
   */
  @Test
  @DisplayName("scanPackageForAnnotatedClasses should discover concrete @AutoComponent classes")
  public void scanPackageForAnnotatedClasses_ValidPackage_ShouldReturnConcreteClasses() {
    final List<Class<?>> classes =
        PureJavaClasspathScannerHelper.scanPackageForAnnotatedClasses(
            CommonConstant.BASE_SCAN_PACKAGE, AutoComponent.class);

    assertThat(classes).isNotEmpty();
    for (final Class<?> candidate : classes) {
      assertThat(candidate.isInterface()).isFalse();
    }
  }

  /**
   * Verifies that guard clauses handle null inputs cleanly.
   */
  @Test
  @DisplayName("scanPackageForAnnotatedTypes should return empty list when inputs are null")
  public void scanPackageForAnnotatedTypes_NullInputs_ShouldReturnEmptyList() {
    assertThat(
            PureJavaClasspathScannerHelper.scanPackageForAnnotatedTypes(
                null, AutoComponent.class))
        .isEmpty();
    assertThat(
            PureJavaClasspathScannerHelper.scanPackageForAnnotatedTypes(
                CommonConstant.BASE_SCAN_PACKAGE, null))
        .isEmpty();
    assertThat(
            PureJavaClasspathScannerHelper.scanPackageForAnnotatedInterfaces(
                null, AutoConfigurationBean.class))
        .isEmpty();
  }

  /**
   * Verifies that isConcreteManageableClass rejects null, interfaces, and annotations while
   * accepting concrete classes.
   */
  @Test
  @DisplayName("isConcreteManageableClass should distinguish concrete classes from interfaces")
  public void isConcreteManageableClass_VariousTypes_ShouldEvaluateCorrectly() {
    assertThat(PureJavaClasspathScannerHelper.isConcreteManageableClass(null)).isFalse();
    assertThat(PureJavaClasspathScannerHelper.isConcreteManageableClass(List.class)).isFalse();
    assertThat(PureJavaClasspathScannerHelper.isConcreteManageableClass(AutoComponent.class))
        .isFalse();
    assertThat(
            PureJavaClasspathScannerHelper.isConcreteManageableClass(
                PureJavaClasspathScannerHelperTest.class))
        .isTrue();
  }

  /**
   * Verifies Windows leading slash detection for URL-decoded paths.
   */
  @Test
  @DisplayName("isWindowsLeadingSlashPath should identify /C:/ style paths")
  public void isWindowsLeadingSlashPath_VariousPaths_ShouldEvaluateCorrectly() {
    assertThat(PureJavaClasspathScannerHelper.isWindowsLeadingSlashPath(null)).isFalse();
    assertThat(PureJavaClasspathScannerHelper.isWindowsLeadingSlashPath("C:/work")).isFalse();
    assertThat(PureJavaClasspathScannerHelper.isWindowsLeadingSlashPath("/a")).isFalse();
    assertThat(PureJavaClasspathScannerHelper.isWindowsLeadingSlashPath("/C:/work")).isTrue();
  }

  /**
   * Verifies JAR file path extraction and BOOT-INF/classes/ entry normalization for Spring Boot
   * executable Fat JARs.
   */
  @Test
  @DisplayName("addJarEntryIfMatchingClass should support standard and BOOT-INF/classes JAR entries")
  public void addJarEntryIfMatchingClass_FatJarAndStandardEntries_ShouldCollectClassNames() {
    final List<String> classNames = new ArrayList<>();
    final String packagePath = "com/example/implementation";

    PureJavaClasspathScannerHelper.addJarEntryIfMatchingClass(
        new JarEntry("BOOT-INF/classes/com/example/implementation/DemoController.class"),
        packagePath,
        classNames);
    PureJavaClasspathScannerHelper.addJarEntryIfMatchingClass(
        new JarEntry("com/example/implementation/DemoEntity.class"),
        packagePath,
        classNames);
    PureJavaClasspathScannerHelper.addJarEntryIfMatchingClass(
        new JarEntry("com/example/implementation/README.txt"),
        packagePath,
        classNames);
    PureJavaClasspathScannerHelper.addJarEntryIfMatchingClass(
        new JarEntry("com/example/other/OtherEntity.class"),
        packagePath,
        classNames);
    PureJavaClasspathScannerHelper.addJarEntryIfMatchingClass(
        new JarEntry("com/example/implementation/"),
        packagePath,
        classNames);

    assertThat(classNames)
        .containsExactly(
            "com.example.implementation.DemoController",
            "com.example.implementation.DemoEntity");
    assertThat(
            PureJavaClasspathScannerHelper.extractJarFilePath(
                "file:/opt/app.jar!/BOOT-INF/classes"))
        .isEqualTo("/opt/app.jar");
    assertThat(
            PureJavaClasspathScannerHelper.extractJarFilePath(
                "nested:/C:/work/app.jar/!BOOT-INF/classes/!/com/example"))
        .isEqualTo("/C:/work/app.jar");
    assertThat(PureJavaClasspathScannerHelper.extractJarFilePath("/opt/app.jar"))
        .isEqualTo("/opt/app.jar");
    PureJavaClasspathScannerHelper.collectClassNamesFromJarFile(null, packagePath, classNames);
    assertThat(classNames).hasSize(CommonConstant.TWO);
  }
}

