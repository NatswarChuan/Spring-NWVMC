package io.github.natswarchuan.module.studio.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.common.constant.EscapeHatchConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.studio.dto.EjectedCodeBundleDto;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests verifying Stage 2 zero-lock-in Code Ejection bundle synthesis in {@link
 * ControllerEjectionHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class ControllerEjectionHelperTest {

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  public void testEjectControllerByNameProducesAllFiveSpringBootArtifacts() {
    final DevStudioRegistryHelper registryHelper = mock(DevStudioRegistryHelper.class);
    final EntityMetadataIntrospectorHelper introspectorHelper =
        mock(EntityMetadataIntrospectorHelper.class);
    when(introspectorHelper.resolveEntityClassByName("SampleAotEntity"))
        .thenReturn((Class) SampleAotEntity.class);
    when(registryHelper.getRegisteredControllers())
        .thenReturn(Map.of("/api/v1/sample-aots", "SampleAotEntity"));

    final ControllerEjectionHelper helper =
        new ControllerEjectionHelper(registryHelper, introspectorHelper);

    final EjectedCodeBundleDto bundle = helper.ejectControllerByName("SampleAotEntity");

    assertThat(bundle.getEntityName()).isEqualTo("SampleAotEntity");
    assertThat(bundle.getBasePath()).isEqualTo("/api/v1/sample-aots");
    assertThat(bundle.getPackageName()).isEqualTo(SampleAotEntity.class.getPackage().getName());
    assertThat(bundle.getGeneratedFiles())
        .containsKeys(
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_CONTROLLER_FILE,
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_FILE,
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_IMPL_FILE,
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_REPOSITORY_FILE,
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_DTO_FILE);
    final String dtoSource =
        bundle.getGeneratedFiles().get("SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_DTO_FILE);
    assertThat(dtoSource).contains(".builder()").contains("fromEntity").contains("toEntity");
    final String serviceImplSource =
        bundle
            .getGeneratedFiles()
            .get("SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_IMPL_FILE);
    assertThat(serviceImplSource)
        .contains("request.applyMutableFields(existing)")
        .contains("ResponseStatusException(HttpStatus.NOT_FOUND");
  }

  @Test
  public void testEjectControllerRejectsNullBlankAndMissingEntityTarget() {
    final DevStudioRegistryHelper registryHelper = mock(DevStudioRegistryHelper.class);
    final EntityMetadataIntrospectorHelper introspectorHelper =
        mock(EntityMetadataIntrospectorHelper.class);
    final ControllerEjectionHelper helper =
        new ControllerEjectionHelper(registryHelper, introspectorHelper);

    assertThatThrownBy(() -> helper.ejectControllerByName(null))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.BAD_REQUEST));

    assertThatThrownBy(() -> helper.ejectControllerByName("   "))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.BAD_REQUEST));

    when(introspectorHelper.resolveEntityClassByName("Unknown")).thenReturn(null);
    assertThatThrownBy(() -> helper.ejectControllerByName("Unknown"))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.NOT_FOUND));
  }

  @Test
  public void testResolveRegisteredBasePathFallsBackToPluralKebabCase() {
    final DevStudioRegistryHelper registryHelper = mock(DevStudioRegistryHelper.class);
    final EntityMetadataIntrospectorHelper introspectorHelper =
        mock(EntityMetadataIntrospectorHelper.class);
    when(registryHelper.getRegisteredControllers()).thenReturn(Map.of());
    final ControllerEjectionHelper helper =
        new ControllerEjectionHelper(registryHelper, introspectorHelper);

    assertThat(helper.resolveRegisteredBasePath("Product")).isEqualTo("/api/v1/products");
  }

  @Test
  public void testEjectControllerOutputCompilesCleanlyWithSystemJavaCompiler(
      @TempDir final Path tempDir) throws IOException {
    final DevStudioRegistryHelper registryHelper = mock(DevStudioRegistryHelper.class);
    final EntityMetadataIntrospectorHelper introspectorHelper =
        mock(EntityMetadataIntrospectorHelper.class);
    when(introspectorHelper.resolveEntityClassByName("SampleAotEntity"))
        .thenReturn((Class) SampleAotEntity.class);
    when(registryHelper.getRegisteredControllers())
        .thenReturn(Map.of("/api/v1/sample-aots", "SampleAotEntity"));

    final ControllerEjectionHelper helper =
        new ControllerEjectionHelper(registryHelper, introspectorHelper);
    final EjectedCodeBundleDto bundle = helper.ejectControllerByName("SampleAotEntity");

    final String basePkgDir = bundle.getPackageName().replace('.', '/');
    final Path srcDir = tempDir.resolve("src");
    final Path outDir = tempDir.resolve("out");
    Files.createDirectories(outDir);

    final List<Path> writtenSources = new ArrayList<>();
    for (final Map.Entry<String, String> entry : bundle.getGeneratedFiles().entrySet()) {
      final Path targetFile = resolveEjectedTargetFile(srcDir, basePkgDir, entry.getKey());
      Files.createDirectories(targetFile.getParent());
      Files.writeString(targetFile, entry.getValue(), StandardCharsets.UTF_8);
      writtenSources.add(targetFile);
    }

    final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    assertThat(compiler).isNotNull();
    final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    try (StandardJavaFileManager fileManager =
        compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
      final Iterable<? extends JavaFileObject> compilationUnits =
          fileManager.getJavaFileObjectsFromPaths(writtenSources);
      final List<String> options =
          List.of("-classpath", System.getProperty("java.class.path"), "-d", outDir.toString());
      final Boolean compiled =
          compiler.getTask(null, fileManager, diagnostics, options, null, compilationUnits).call();
      assertThat(compiled).withFailMessage(() -> diagnostics.getDiagnostics().toString()).isTrue();
    }
    assertThat(bundle.getGeneratedFiles()).hasSize(5);
    assertThat(bundle.getMigrationChecklist())
        .isNotBlank()
        .contains("SampleAotEntity")
        .contains("Migration Checklist");
  }

  /**
   * Resolves the Java package subfolder matching each ejected file suffix.
   *
   * @param srcRoot root source folder
   * @param basePkgPath slash-delimited root package
   * @param fileName generated Java file name
   * @return destination source path
   */
  public Path resolveEjectedTargetFile(
      final Path srcRoot, final String basePkgPath, final String fileName) {
    final String subFolder = resolveEjectedSubFolder(fileName);
    return srcRoot.resolve(basePkgPath).resolve(subFolder).resolve(fileName);
  }

  /**
   * Maps an ejected artifact filename to its convention-based subpackage.
   *
   * @param fileName generated Java file name
   * @return relative subpackage path
   */
  public String resolveEjectedSubFolder(final String fileName) {
    if (fileName.endsWith(EscapeHatchConstant.SUFFIX_EJECTED_CONTROLLER_FILE)) {
      return "ejected/controller";
    }
    if (fileName.endsWith(EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_FILE)) {
      return "ejected/service";
    }
    if (fileName.endsWith(EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_IMPL_FILE)) {
      return "ejected/service/impl";
    }
    if (fileName.endsWith(EscapeHatchConstant.SUFFIX_EJECTED_REPOSITORY_FILE)) {
      return "ejected/repository";
    }
    return "ejected/dto";
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  public void testEjectProtectedLongConstraintEntityCompilesCleanly(@TempDir final Path tempDir)
      throws IOException {
    final DevStudioRegistryHelper registryHelper = mock(DevStudioRegistryHelper.class);
    final EntityMetadataIntrospectorHelper introspectorHelper =
        mock(EntityMetadataIntrospectorHelper.class);
    when(introspectorHelper.resolveEntityClassByName("SampleProtectedEjectEntity"))
        .thenReturn((Class) SampleProtectedEjectEntity.class);
    when(registryHelper.getRegisteredControllers())
        .thenReturn(Map.of("/api/v1/protected-items", "SampleProtectedEjectEntity"));

    final ControllerEjectionHelper helper =
        new ControllerEjectionHelper(registryHelper, introspectorHelper);
    final EjectedCodeBundleDto bundle = helper.ejectControllerByName("SampleProtectedEjectEntity");
    final String dtoSource =
        bundle
            .getGeneratedFiles()
            .get("SampleProtectedEjectEntity" + EscapeHatchConstant.SUFFIX_EJECTED_DTO_FILE);
    assertThat(dtoSource).contains("10000000000L");
    assertThat(dtoSource).doesNotContain(".merchantTenantId(this.merchantTenantId)");
    assertThat(dtoSource).doesNotContain(".sellerId(this.sellerId)");
    assertThat(bundle.getMigrationChecklist()).contains("soft-delete").contains("@EntityGraph");

    final String basePkgDir = bundle.getPackageName().replace('.', '/');
    final Path srcDir = tempDir.resolve("src");
    final Path outDir = tempDir.resolve("out");
    Files.createDirectories(outDir);
    final List<Path> writtenSources = new ArrayList<>();
    for (final Map.Entry<String, String> entry : bundle.getGeneratedFiles().entrySet()) {
      final Path targetFile = resolveEjectedTargetFile(srcDir, basePkgDir, entry.getKey());
      Files.createDirectories(targetFile.getParent());
      Files.writeString(targetFile, entry.getValue(), StandardCharsets.UTF_8);
      writtenSources.add(targetFile);
    }
    final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    assertThat(compiler).isNotNull();
    final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    try (StandardJavaFileManager fileManager =
        compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
      final Iterable<? extends JavaFileObject> compilationUnits =
          fileManager.getJavaFileObjectsFromPaths(writtenSources);
      final List<String> options =
          List.of("-classpath", System.getProperty("java.class.path"), "-d", outDir.toString());
      final Boolean compiled =
          compiler.getTask(null, fileManager, diagnostics, options, null, compilationUnits).call();
      assertThat(compiled).withFailMessage(() -> diagnostics.getDiagnostics().toString()).isTrue();
    }
  }
}
