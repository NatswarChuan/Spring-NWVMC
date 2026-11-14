package io.github.natswarchuan.module.cache.http.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link HttpCacheConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class HttpCacheConstantTest {

  @Test
  @DisplayName("Should verify HttpCacheConstant values")
  void shouldVerifyConstants() {
    assertThat(HttpCacheConstant.DEFAULT_MAX_AGE_SECONDS).isEqualTo(60);
    assertThat(HttpCacheConstant.HEADER_IF_NONE_MATCH).isEqualTo("If-None-Match");
    assertThat(HttpCacheConstant.HEADER_ETAG).isEqualTo("ETag");
    assertThat(HttpCacheConstant.HEADER_CACHE_CONTROL).isEqualTo("Cache-Control");
    assertThat(HttpCacheConstant.PREFIX_WEAK_ETAG).isEqualTo("W/\"");
    assertThat(HttpCacheConstant.SUFFIX_ETAG).isEqualTo("\"");
    assertThat(HttpCacheConstant.DIRECTIVE_PUBLIC).isNotEmpty();
    assertThat(HttpCacheConstant.DIRECTIVE_PRIVATE).isNotEmpty();
    assertThat(HttpCacheConstant.DIRECTIVE_MUST_REVALIDATE).isNotEmpty();
    assertThat(HttpCacheConstant.HASH_ALGORITHM).isEqualTo("SHA-256");
    assertThat(HttpCacheConstant.LOG_CACHE_HIT).isNotEmpty();
    assertThat(HttpCacheConstant.LOG_CACHE_ATTACHED).isNotEmpty();
    assertThat(HttpCacheConstant.LOG_HASH_COMPUTED).isNotEmpty();
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<HttpCacheConstant> constructor = HttpCacheConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}

