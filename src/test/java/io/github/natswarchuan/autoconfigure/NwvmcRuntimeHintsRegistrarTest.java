package io.github.natswarchuan.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import io.github.natswarchuan.common.constant.AotConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.AotRuntimeHintsUtil;
import io.github.natswarchuan.common.util.FrameworkVersionUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.lock.helper.DistributedLockManagerHelper;
import io.github.natswarchuan.module.storage.controller.FileStorageController;
import io.github.natswarchuan.module.webhook.helper.WebhookDispatcherHelper;
import org.junit.jupiter.api.Test;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

/**
 * Unit tests verifying GraalVM Native Image and Spring AOT {@link NwvmcRuntimeHintsRegistrar}
 * hints using {@link RuntimeHintsPredicates}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class NwvmcRuntimeHintsRegistrarTest {

  @Test
  public void registerHints_ValidRuntimeHints_RegistersProxiesEntitiesAndResources() {
    final RuntimeHints hints = new RuntimeHints();
    final NwvmcRuntimeHintsRegistrar registrar = new NwvmcRuntimeHintsRegistrar();

    registrar.registerHints(hints, Thread.currentThread().getContextClassLoader());

    assertThat(RuntimeHintsPredicates.proxies().forInterfaces(SampleAotController.class))
        .accepts(hints);
    assertThat(
            RuntimeHintsPredicates.reflection()
                .onType(SampleAotEntity.class)
                .withMemberCategories(
                    MemberCategory.INVOKE_PUBLIC_CONSTRUCTORS, MemberCategory.DECLARED_FIELDS))
        .accepts(hints);
    assertThat(RuntimeHintsPredicates.reflection().onType(ApiResponse.class)).accepts(hints);
    assertThat(RuntimeHintsPredicates.reflection().onType(ControllerToApiProperties.class))
        .accepts(hints);
    assertThat(RuntimeHintsPredicates.reflection().onType(DistributedLockManagerHelper.class))
        .accepts(hints);
    assertThat(RuntimeHintsPredicates.reflection().onType(WebhookDispatcherHelper.class))
        .accepts(hints);
    assertThat(RuntimeHintsPredicates.reflection().onType(FileStorageController.class))
        .accepts(hints);
    assertThat(RuntimeHintsPredicates.reflection().onType(FrameworkVersionUtil.class))
        .accepts(hints);
    assertThat(
            RuntimeHintsPredicates.proxies()
                .forInterfaces(
                    org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody.class))
        .accepts(hints);
    assertThat(
            RuntimeHintsPredicates.reflection()
                .onType(
                    io.github.natswarchuan.module.storage.provider.GoogleCloudStorageProvider.class))
        .accepts(hints);
    assertThat(
            RuntimeHintsPredicates.reflection()
                .onType(
                    io.github.natswarchuan.module.cluster.provider.RedisIdempotencyStoreProvider.class))
        .accepts(hints);
    assertThat(
            RuntimeHintsPredicates.reflection()
                .onType(io.github.natswarchuan.exception.ServiceUnavailableBusinessException.class))
        .accepts(hints);
    assertThat(RuntimeHintsPredicates.resource().forResource(AotConstant.RESOURCE_ORM_XML))
        .accepts(hints);
    assertThat(RuntimeHintsPredicates.resource().forResource(AotConstant.RESOURCE_AOT_FACTORIES))
        .accepts(hints);
  }

  @Test
  public void registerHints_NullRuntimeHints_HandlesGuardClauseSafely() {
    final NwvmcRuntimeHintsRegistrar registrar = new NwvmcRuntimeHintsRegistrar();

    assertThatCode(
            () -> registrar.registerHints(null, Thread.currentThread().getContextClassLoader()))
        .doesNotThrowAnyException();
  }

  @Test
  public void registerFullReflectionHint_PrimitiveAndJavaLangTypes_AreSkippedSafely() {
    final RuntimeHints hints = new RuntimeHints();

    AotRuntimeHintsUtil.registerFullReflectionHint(hints, null);
    AotRuntimeHintsUtil.registerFullReflectionHint(hints, int.class);
    AotRuntimeHintsUtil.registerFullReflectionHint(hints, String.class);

    assertThat(RuntimeHintsPredicates.reflection().onType(String.class)).rejects(hints);
  }
}
