package io.github.natswarchuan.module.schema.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.module.schema.constant.ZodAndClientTestConstant;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link ZodAndClientGeneratorUtil} schema synthesis and Fetch client code.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class ZodAndClientGeneratorUtilTest {

  @Test
  @DisplayName("Should reject reflective instantiation of static utility class")
  public void testConstructor_ThrowsUnsupportedOperationException() throws NoSuchMethodException {
    final Constructor<ZodAndClientGeneratorUtil> ctor =
        ZodAndClientGeneratorUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should return empty string when generating Zod or Client schema for null entity")
  public void testNullEntityGuards_ReturnEmptyString() {
    assertThat(ZodAndClientGeneratorUtil.generateZodSchema(null)).isEmpty();
    assertThat(ZodAndClientGeneratorUtil.generateTypedApiClient(null)).isEmpty();
  }

  @Test
  @DisplayName("Should synthesize Zod schema with Jakarta constraints, UUID, ISO dates, and arrays")
  public void testGenerateZodSchema_IncludesAllFieldConstraintsAndInferredType() {
    final String generated = ZodAndClientGeneratorUtil.generateZodSchema(SampleZodEntity.class);

    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_EXPORT);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_TYPE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_ID_LINE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_CODE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_EMAIL_LINE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_PRIORITY_LINE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_AMOUNT_LINE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_DUE_DATE_LINE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_CREATED_AT_LINE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_ACTIVE_LINE);
    assertThat(generated).contains(ZodAndClientTestConstant.EXPECTED_ZOD_TAGS_LINE);
  }

  @Test
  @DisplayName("Should generate typed TypeScript Fetch REST client aligned with entity endpoint")
  public void testGenerateTypedApiClient_IncludesCrudMethodsAndBearerSupport() {
    final String clientCode =
        ZodAndClientGeneratorUtil.generateTypedApiClient(SampleZodEntity.class);

    assertThat(clientCode).contains(ZodAndClientTestConstant.EXPECTED_CLIENT_EXPORT);
    assertThat(clientCode).contains(ZodAndClientTestConstant.EXPECTED_CLIENT_BASE_PATH);
    assertThat(clientCode).contains("import type { SampleZodEntity } from './typescript';");
    assertThat(clientCode).contains("list(query?: Record<string, string>");
    assertThat(clientCode).contains("getById(id: string");
    assertThat(clientCode).contains("create(payload: Partial<SampleZodEntity>");
    assertThat(clientCode).contains("update(id: string");
    assertThat(clientCode).contains("patch(id: string");
    assertThat(clientCode).contains("remove(id: string");
  }
}
