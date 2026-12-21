package io.github.natswarchuan.module.graphql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.dto.GraphQLSchemaIntrospectionDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLTypeDescriptorDto;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure Java stateless utility supporting GraphQL variable substitution, selection field parsing,
 * and {@code __schema} / {@code __type} introspection synthesis.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public final class GraphQLQueryIntrospectionUtil {

  private GraphQLQueryIntrospectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Substitutes {@code $variable} placeholders in a GraphQL query using request variables.
   *
   * @param query raw GraphQL query string
   * @param variables request variable map (nullable)
   * @return resolved GraphQL query text
   */
  public static String substituteVariables(final String query, final Map<String, ?> variables) {
    final String unwrapped = unwrapRootOperationBlock(query);
    return GraphQLQueryParserUtil.substituteVariablesSinglePass(unwrapped, variables);
  }

  /**
   * Unwraps an outer {@code query { ... }} or {@code { ... }} document wrapper when inner field
   * selection blocks exist so regex operation extraction matches inner fields cleanly.
   *
   * @param query trimmed GraphQL document text
   * @return unwrapped operation fields block
   */
  public static String unwrapRootOperationBlock(final String query) {
    if (Objects.isNull(query)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String trimmed = query.trim();
    final int openIdx = trimmed.indexOf(GraphQLConstant.CHAR_OPEN_BRACE);
    final int closeIdx = trimmed.lastIndexOf(GraphQLConstant.CHAR_CLOSE_BRACE);
    if (openIdx < CommonConstant.ZERO) {
      return trimmed;
    }
    if (closeIdx <= openIdx) {
      return trimmed;
    }
    final String prefix = trimmed.substring(CommonConstant.ZERO, openIdx).trim();
    final String inner = trimmed.substring(openIdx + CommonConstant.ONE, closeIdx).trim();
    if (!inner.contains(String.valueOf(GraphQLConstant.CHAR_OPEN_BRACE))) {
      return trimmed;
    }
    if (prefix.isEmpty()) {
      return inner;
    }
    if (prefix.startsWith(GraphQLConstant.KEYWORD_QUERY)) {
      return inner;
    }
    if (prefix.startsWith(GraphQLConstant.KEYWORD_MUTATION)) {
      return inner;
    }
    return trimmed;
  }

  /**
   * Replaces a single {@code $name} variable occurrence inside the query string.
   *
   * @param <V> variable value type
   * @param query candidate GraphQL query string
   * @param key variable identifier
   * @param rawValue variable value
   * @return updated query string
   */
  public static <V> String replaceSingleVariable(
      final String query, final String key, final V rawValue) {
    if (Objects.isNull(key)) {
      return query;
    }
    final String token = GraphQLConstant.VARIABLE_PREFIX + key;
    if (!query.contains(token)) {
      return query;
    }
    final String formatted = formatVariableLiteral(rawValue);
    final String regex = Pattern.quote(token) + GraphQLConstant.REGEX_VARIABLE_BOUNDARY;
    return query.replaceAll(regex, Matcher.quoteReplacement(formatted));
  }

  /**
   * Formats a variable value as an escaped inline GraphQL argument literal.
   *
   * @param <V> variable value type
   * @param rawValue variable value instance
   * @return formatted GraphQL literal
   */
  public static <V> String formatVariableLiteral(final V rawValue) {
    if (Objects.isNull(rawValue)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (rawValue instanceof Number) {
      return String.valueOf(rawValue);
    }
    if (rawValue instanceof Boolean) {
      return String.valueOf(rawValue);
    }
    return GraphQLConstant.CHAR_DOUBLE_QUOTE
        + escapeGraphQLString(String.valueOf(rawValue))
        + GraphQLConstant.CHAR_DOUBLE_QUOTE;
  }

  /**
   * Escapes backslash, double-quote, newline, carriage-return, and tab characters in inline
   * GraphQL string arguments to block structural query injection.
   *
   * @param value raw text value
   * @return safely escaped GraphQL string content
   */
  public static String escapeGraphQLString(final String value) {
    return value
        .replace(GraphQLConstant.CHAR_BACKSLASH, GraphQLConstant.ESCAPED_BACKSLASH)
        .replace(
            String.valueOf(GraphQLConstant.CHAR_DOUBLE_QUOTE), GraphQLConstant.ESCAPED_QUOTE)
        .replace(CommonConstant.NEW_LINE, GraphQLConstant.ESCAPED_NEWLINE)
        .replace(GraphQLConstant.CHAR_CR, GraphQLConstant.ESCAPED_CR)
        .replace(GraphQLConstant.CHAR_TAB, GraphQLConstant.ESCAPED_TAB);
  }

  /**
   * Parses requested GraphQL selection fields into a deduplicated set containing {@code id}.
   *
   * @param fieldsString GraphQL selection set text
   * @return allowed field names set, or {@code null} when no explicit subset was requested
   */
  public static Set<String> parseAllowedFieldSet(final String fieldsString) {
    if (Objects.isNull(fieldsString)) {
      return null;
    }
    final String trimmedFields = fieldsString.trim();
    if (trimmedFields.isEmpty()) {
      return null;
    }
    final Set<String> allowedFields =
        new HashSet<>(List.of(trimmedFields.split(GraphQLConstant.REGEX_SPLIT_FIELDS)));
    allowedFields.add(CommonConstant.FIELD_ID);
    return allowedFields;
  }

  /** Builds caller-scoped schema introspection stripping restricted {@code @FieldSecurity} fields. */
  public static GraphQLSchemaIntrospectionDto buildSchemaIntrospection(
      final EntityMetadataIntrospectorHelper introspectorHelper,
      final FieldSecurityMaskingHelper maskingHelper) {
    final Map<String, Class<?>> registered = introspectorHelper.getAllRegisteredEntities();
    final List<GraphQLTypeDescriptorDto> types = new ArrayList<>();
    for (final Class<?> entityClass : registered.values()) {
      types.add(buildTypeDescriptor(introspectorHelper, entityClass, maskingHelper));
    }
    return GraphQLSchemaIntrospectionDto.builder().types(types).build();
  }

  /**
   * Builds a {@link GraphQLSchemaIntrospectionDto} enumerating all registered domain entities.
   *
   * @param introspectorHelper metadata introspector helper
   * @return strongly typed GraphQL schema introspection DTO
   */
  public static GraphQLSchemaIntrospectionDto buildSchemaIntrospection(
      final EntityMetadataIntrospectorHelper introspectorHelper) {
    return buildSchemaIntrospection(introspectorHelper, null);
  }

  /** Resolves caller-scoped type introspection stripping restricted fields. */
  public static GraphQLTypeDescriptorDto resolveTypeIntrospection(
      final EntityMetadataIntrospectorHelper introspectorHelper,
      final String argsString,
      final FieldSecurityMaskingHelper maskingHelper) {
    if (Objects.isNull(argsString)) {
      return null;
    }
    final Matcher matcher = GraphQLConstant.ARG_NAME_PATTERN.matcher(argsString);
    if (!matcher.find()) {
      return null;
    }
    final String targetType = matcher.group(CommonConstant.ONE);
    final Class<?> entityClass = introspectorHelper.resolveEntityClassByName(targetType);
    if (Objects.isNull(entityClass)) {
      return null;
    }
    return buildTypeDescriptor(introspectorHelper, entityClass, maskingHelper);
  }

  /**
   * Resolves a single {@link GraphQLTypeDescriptorDto} for a {@code __type(name: "...")} query.
   *
   * @param introspectorHelper metadata introspector helper
   * @param argsString GraphQL argument string
   * @return matching type descriptor, or {@code null} when unresolved
   */
  public static GraphQLTypeDescriptorDto resolveTypeIntrospection(
      final EntityMetadataIntrospectorHelper introspectorHelper, final String argsString) {
    return resolveTypeIntrospection(introspectorHelper, argsString, null);
  }

  /** Extracts caller-scoped type descriptor omitting restricted fields. */
  public static GraphQLTypeDescriptorDto buildTypeDescriptor(
      final EntityMetadataIntrospectorHelper introspectorHelper,
      final Class<?> entityClass,
      final FieldSecurityMaskingHelper maskingHelper) {
    final EntityMetadataDto metadata = introspectorHelper.extractEntityMetadata(entityClass);
    final List<String> fields = filterVisibleFields(entityClass, metadata.getBasicFields(), maskingHelper);
    return GraphQLTypeDescriptorDto.builder()
        .name(metadata.getEntityName())
        .endpointBasePath(metadata.getEndpointBasePath())
        .fields(fields)
        .build();
  }

  /** Filters entity basic field names against {@link FieldSecurityMaskingHelper} when active. */
  public static List<String> filterVisibleFields(
      final Class<?> entityClass,
      final List<String> basicFields,
      final FieldSecurityMaskingHelper maskingHelper) {
    if (Objects.isNull(basicFields)) {
      return List.of();
    }
    if (Objects.isNull(maskingHelper)) {
      return basicFields;
    }
    final List<String> visible = new ArrayList<>(basicFields.size());
    for (final String field : basicFields) {
      if (maskingHelper.canCallerViewField(entityClass, field)) {
        visible.add(field);
      }
    }
    return visible;
  }

  /**
   * Extracts a {@link GraphQLTypeDescriptorDto} from a domain entity class.
   *
   * @param introspectorHelper metadata introspector helper
   * @param entityClass domain entity class
   * @return populated {@link GraphQLTypeDescriptorDto}
   */
  public static GraphQLTypeDescriptorDto buildTypeDescriptor(
      final EntityMetadataIntrospectorHelper introspectorHelper, final Class<?> entityClass) {
    return buildTypeDescriptor(introspectorHelper, entityClass, null);
  }
}
