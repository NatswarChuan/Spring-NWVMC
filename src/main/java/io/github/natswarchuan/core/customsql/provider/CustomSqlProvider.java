package io.github.natswarchuan.core.customsql.provider;


import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.Map;

/**
 * Service Provider Interface (SPI) allowing enterprise software engineers to write
 * dynamic, complex SQL logic (equivalent to MyBatis {@code <if>}, {@code <choose>}, {@code <where>})
 * entirely in type-safe Java without external XML or heavy frameworks.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public interface CustomSqlProvider {

  /**
   * Generates a dynamic native or JPQL SQL string based on runtime parameters.
   *
   * @param queryName logical name or method identifier
   * @param parameters map of runtime parameters passed into the controller method
   * @return dynamic SQL query string
   */
  default String generateSql(final String queryName, final Map<String, Object> parameters) {
    return CommonConstant.EMPTY_STRING;
  }
}

