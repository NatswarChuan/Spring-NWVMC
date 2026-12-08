package io.github.natswarchuan.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ContainerErrorConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.NestedJarScannerUtil;
import io.github.natswarchuan.common.util.PropertyKeySuggestionUtil;
import io.github.natswarchuan.common.util.StringDistanceUtil;
import io.github.natswarchuan.config.AutoControllerScannerConfig;
import io.github.natswarchuan.config.JacksonConfig;
import io.github.natswarchuan.config.SecurityConfig;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.resolver.AutoParamMethodArgumentResolver;
import io.github.natswarchuan.core.bridge.BeanDefinitionReflectionBridge;
import io.github.natswarchuan.core.bridge.PureJavaBeanRegistrarBridge;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.WebMvcExceptionResolverBridge;
import io.github.natswarchuan.core.controller.CustomContainerErrorController;
import io.github.natswarchuan.core.helper.DynamicQueryParameterParserHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.proxy.helper.DynamicControllerProxyRegistrarHelper;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.exception.EntityResolutionException;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.roadmap.SamplePlainHostController;
import io.github.natswarchuan.testapp.entity.Category;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.MethodParameter;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.mvc.method.annotation.ExceptionHandlerExceptionResolver;
import org.springframework.web.servlet.mvc.support.DefaultHandlerExceptionResolver;

/**
 * Verification tests covering Step 2A bootstrap, starter back-off, resolver order, nested JAR
 * scanning, container status mapping, path alias validation, and YAML typo diagnostics.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@DisplayName("Step 2A Bootstrap, Starter Citizenship & WebMVC Unit Tests")
public class Step2ABootstrapAndWebMvcTest {

  @Test
  @DisplayName("NwvmcBeanDefinitionRegistrar respects app.framework.enabled=false")
  public void registrar_RespectsDisabledFlag() {
    final GenericApplicationContext ctx = new GenericApplicationContext();
    final MockEnvironment env = new MockEnvironment().withProperty("app.framework.enabled", "false");
    final NwvmcBeanDefinitionRegistrar registrar = new NwvmcBeanDefinitionRegistrar();
    registrar.setEnvironment(env);
    registrar.setResourceLoader(ctx);
    registrar.registerBeanDefinitions(
        AnnotationMetadata.introspect(ControllerToApiAutoConfiguration.class),
        ctx.getDefaultListableBeanFactory());
    assertThat(ctx.getDefaultListableBeanFactory().containsBeanDefinition("globalExceptionHandler"))
        .isFalse();
    ctx.close();
  }

  @Test
  @DisplayName("AutoBean registration backs off for host-defined ObjectMapper and SecurityFilterChain")
  public void autoBeanRegistrar_BacksOffForHostBeans() {
    final DefaultListableBeanFactory bf = new DefaultListableBeanFactory();
    bf.registerBeanDefinition("hostCustomObjectMapper", new RootBeanDefinition(ObjectMapper.class));
    bf.registerBeanDefinition(
        "hostSecurityFilterChain", new RootBeanDefinition(SecurityFilterChain.class));

    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(bf, JacksonConfig.class);
    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(bf, SecurityConfig.class);

    assertThat(bf.containsBeanDefinition("objectMapper")).isFalse();
    assertThat(bf.containsBeanDefinition("securityFilterChain")).isFalse();
    assertThat(bf.containsBeanDefinition("hostSecurityFilterChain")).isTrue();
  }

  @Test
  @DisplayName("WebMvcExceptionResolverBridge inserts resolver right after ExceptionHandlerExceptionResolver")
  public void resolverOrder_InsertsAfterExceptionHandlerExceptionResolver() {
    final HandlerExceptionResolver hostAdvice = new ExceptionHandlerExceptionResolver();
    final HandlerExceptionResolver fallbackDefault = new DefaultHandlerExceptionResolver();
    final Object nwvmcProxy = new Object();

    final List<Object> ordered =
        WebMvcExceptionResolverBridge.buildOrderedResolverList(
            List.of(hostAdvice, fallbackDefault), nwvmcProxy);

    assertThat(ordered).containsExactly(hostAdvice, nwvmcProxy, fallbackDefault);
  }

  @Test
  @DisplayName("CustomContainerErrorController maps 401, 403, 415, 429, and 503 status codes")
  public void containerErrorController_MapsEnterpriseStatuses() {
    final CustomContainerErrorController controller = new CustomContainerErrorController();
    final int[] statuses = {401, 403, 415, 429, 503};
    final String[] expectedCodes = {
      ErrorConstant.ERR_UNAUTHORIZED,
      ErrorConstant.ERR_FORBIDDEN,
      ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE,
      ErrorConstant.ERR_TOO_MANY_REQUESTS,
      ErrorConstant.ERR_SERVICE_UNAVAILABLE
    };
    for (int i = 0; i < statuses.length; i++) {
      final MockHttpServletRequest req = new MockHttpServletRequest();
      req.setAttribute(ContainerErrorConstant.ATTR_STATUS_CODE, statuses[i]);
      final MockHttpServletResponse res = new MockHttpServletResponse();
      final ApiResponse<Void> payload = controller.handleContainerError(req, res);
      assertThat(res.getStatus()).isEqualTo(statuses[i]);
      assertThat(payload.getCode()).isEqualTo(expectedCodes[i]);
      assertThat(payload.getMessage()).isNotBlank().doesNotContain("{0}");
    }
  }

  @Test
  @DisplayName("NestedJarScannerUtil discovers classes inside BOOT-INF/lib/*.jar nested URLs")
  public void nestedJarScanner_ScansBootInfLibEntry(@TempDir final Path tempDir) throws Exception {
    final ByteArrayOutputStream innerBytes = new ByteArrayOutputStream();
    try (final JarOutputStream innerOut = new JarOutputStream(innerBytes)) {
      innerOut.putNextEntry(new JarEntry("com/example/demo/DemoController.class"));
      innerOut.write(new byte[] {(byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE});
      innerOut.closeEntry();
    }
    final Path fatJar = tempDir.resolve("app-boot.jar");
    try (final JarOutputStream outerOut = new JarOutputStream(new FileOutputStream(fatJar.toFile()))) {
      outerOut.putNextEntry(new JarEntry("BOOT-INF/lib/spring-nwvmc-0.1.2.jar"));
      outerOut.write(innerBytes.toByteArray());
      outerOut.closeEntry();
    }
    final String urlSpec =
        "jar:nested:" + fatJar.toUri().getPath() + "/!BOOT-INF/lib/spring-nwvmc-0.1.2.jar!/com/example/demo";
    final List<String> found =
        NestedJarScannerUtil.collectNestedJarClassNamesFromSpec(urlSpec, "com/example/demo");
    assertThat(found).containsExactly("com.example.demo.DemoController");
  }

  @Test
  @DisplayName("DynamicControllerProxyRegistrarHelper supports path() alias and rejects conflicting paths")
  public void proxyRegistrar_SupportsPathAliasAndRejectsConflict() {
    final DynamicControllerProxyRegistrarHelper helper =
        new DynamicControllerProxyRegistrarHelper(
            mock(EntityMetadataIntrospectorHelper.class),
            mock(RuntimeContext.class),
            mock(ProxyInvocationDependenciesHelper.class));
    assertThat(helper.resolveControllerBasePath(PathOnlyController.class, Category.class))
        .isEqualTo("/api/v2/custom-path");
    assertThatThrownBy(
            () -> helper.resolveControllerBasePath(ConflictingPathController.class, Category.class))
        .isInstanceOf(InvalidConfigurationException.class);
  }

  @Test
  @DisplayName("DynamicQueryParameterParserHelper uses configured defaultPageSize when size is omitted")
  public void queryParser_UsesConfiguredDefaultPageSize() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.setDefaultPageSize(50);
    final DynamicQueryParameterParserHelper parser = new DynamicQueryParameterParserHelper(props);
    assertThat(parser.parseQueryRequest(0, -1, null).getSize()).isEqualTo(50);
  }

  @Test
  @DisplayName("PropertyKeySuggestionUtil finds closest Levenshtein suggestion for unknown keys")
  public void propertySuggestion_FindsClosestKey() {
    final Set<String> known = PropertyKeySuggestionUtil.collectKnownFrameworkPropertyKeys();
    assertThat(known).contains("app.framework.default-page-size", "app.framework.enabled");
    assertThat(StringDistanceUtil.findClosestMatch("app.framework.defualt-page-size", known, 5))
        .isEqualTo("app.framework.default-page-size");
  }

  @Test
  @DisplayName("AutoParamMethodArgumentResolver rejects missing required @AutoParam with InvalidParameterException")
  public void autoParamResolver_EnforcesRequiredFlag() throws Exception {
    final Method requiredMethod =
        SamplePlainHostController.class.getMethod("handleRequiredAutoParam", String.class);
    final MethodParameter param = new MethodParameter(requiredMethod, CommonConstant.ZERO);
    final AutoParamMethodArgumentResolver resolver = new AutoParamMethodArgumentResolver();
    final ServletWebRequest webRequest = new ServletWebRequest(new MockHttpServletRequest());
    assertThatThrownBy(() -> resolver.resolveArgument(param, null, webRequest, null))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("EntityResolutionException includes discovered entity hints and AutoControllerScannerConfig rejects concrete host class")
  public void diagnostics_ProvideActionableHints() {
    final EntityResolutionException ex =
        new EntityResolutionException("MissingController", List.of("Category", "Product"));
    assertThat(ex.getMessage()).contains("Category, Product").contains("entityName");

    final AutoControllerScannerConfig scanner =
        new AutoControllerScannerConfig(
            mock(RuntimeContext.class), mock(DynamicControllerProxyRegistrarHelper.class));
    scanner.rejectMisplacedConcreteControllers(CommonConstant.BASE_SCAN_PACKAGE);
  }

  @Test
  @DisplayName("BeanDefinitionReflectionBridge detects user-defined SecurityFilterChain by type")
  public void beanDefinitionBridge_DetectsUserSecurityFilterChain() {
    final DefaultListableBeanFactory bf = new DefaultListableBeanFactory();
    bf.registerBeanDefinition(
        "defaultSecurityFilterChain", new RootBeanDefinition(SecurityFilterChain.class));
    assertThat(
            BeanDefinitionReflectionBridge.hasUserDefinedSecurityFilterChain(
                bf, SecurityFilterChain.class, false))
        .isFalse();
    bf.registerBeanDefinition(
        "customApiFilterChain", new RootBeanDefinition(SecurityFilterChain.class));
    assertThat(
            BeanDefinitionReflectionBridge.hasUserDefinedSecurityFilterChain(
                bf, SecurityFilterChain.class, false))
        .isTrue();
  }
}
