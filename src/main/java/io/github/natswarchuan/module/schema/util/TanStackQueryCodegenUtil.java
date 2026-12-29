package io.github.natswarchuan.module.schema.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import java.util.Objects;

/**
 * Pure stateless code generator emitting typed {@code @tanstack/react-query} hooks ({@code
 * use<Entity>List}, {@code use<Entity>ById}, {@code useCreate<Entity>}, {@code useUpdate<Entity>},
 * {@code useDelete<Entity>}) with automatic query-key invalidation.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class TanStackQueryCodegenUtil {

  private TanStackQueryCodegenUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Generates a TypeScript module exporting typed TanStack Query v5 hooks for {@code entityClass}. */
  public static String generateTanStackHooks(final Class<?> entityClass) {
    return generateTanStackHooks(entityClass, null);
  }

  /** Generates TanStack Query v5 hooks targeting an explicit or derived REST base path. */
  public static String generateTanStackHooks(
      final Class<?> entityClass, final String customBasePath) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String entity = entityClass.getSimpleName();
    final String key = entity.toLowerCase(java.util.Locale.ROOT);
    final String basePath = resolvePath(entityClass, customBasePath);
    final StringBuilder sb = new StringBuilder();
    appendImports(sb, entity, basePath);
    appendQueryHooks(sb, entity, key);
    appendMutationHooks(sb, entity, key);
    return sb.toString();
  }

  /** Resolves explicit or default entity REST path. */
  public static String resolvePath(final Class<?> entityClass, final String customBasePath) {
    if (Objects.nonNull(customBasePath)) {
      if (!customBasePath.isBlank()) {
        return customBasePath.trim();
      }
    }
    return NamingConventionUtil.buildRestEndpointPath(entityClass.getSimpleName());
  }

  /** Appends imports and query-key constants. */
  public static void appendImports(
      final StringBuilder sb, final String entity, final String basePath) {
    sb.append("import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';\n")
        .append("import type { ")
        .append(entity)
        .append(" } from './")
        .append(entity)
        .append(".types';\n\n")
        .append("export const ")
        .append(entity.toUpperCase(java.util.Locale.ROOT))
        .append("_BASE_PATH = '")
        .append(basePath)
        .append("';\n\n");
  }

  /** Appends {@code use<Entity>List} and {@code use<Entity>ById} read hooks. */
  public static void appendQueryHooks(
      final StringBuilder sb, final String entity, final String key) {
    final String pathConst = entity.toUpperCase(java.util.Locale.ROOT) + "_BASE_PATH";
    sb.append("export function use")
        .append(entity)
        .append("List(page = 0, size = 20) {\n")
        .append("  return useQuery({\n")
        .append("    queryKey: ['")
        .append(key)
        .append("', 'list', page, size],\n")
        .append("    queryFn: async () => (await fetch(`${")
        .append(pathConst)
        .append("}?page=${page}&size=${size}`)).json(),\n")
        .append("  });\n}\n\n")
        .append("export function use")
        .append(entity)
        .append("ById(id: string) {\n")
        .append("  return useQuery({\n")
        .append("    queryKey: ['")
        .append(key)
        .append("', 'detail', id],\n")
        .append("    enabled: Boolean(id),\n")
        .append("    queryFn: async () => (await fetch(`${")
        .append(pathConst)
        .append("}/${id}`)).json(),\n")
        .append("  });\n}\n\n");
  }

  /** Appends create/update/delete mutation hooks with automatic list invalidation. */
  public static void appendMutationHooks(
      final StringBuilder sb, final String entity, final String key) {
    final String pathConst = entity.toUpperCase(java.util.Locale.ROOT) + "_BASE_PATH";
    sb.append("export function useCreate")
        .append(entity)
        .append("() {\n  const qc = useQueryClient();\n  return useMutation({\n")
        .append("    mutationFn: async (body: Partial<")
        .append(entity)
        .append(">) => (await fetch(")
        .append(pathConst)
        .append(", { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })).json(),\n")
        .append("    onSuccess: () => qc.invalidateQueries({ queryKey: ['")
        .append(key)
        .append("'] }),\n  });\n}\n\n")
        .append("export function useUpdate")
        .append(entity)
        .append("() {\n  const qc = useQueryClient();\n  return useMutation({\n")
        .append("    mutationFn: async ({ id, body }: { id: string; body: Partial<")
        .append(entity)
        .append("> }) => (await fetch(`${")
        .append(pathConst)
        .append("}/${id}`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })).json(),\n")
        .append("    onSuccess: () => qc.invalidateQueries({ queryKey: ['")
        .append(key)
        .append("'] }),\n  });\n}\n\n")
        .append("export function useDelete")
        .append(entity)
        .append("() {\n  const qc = useQueryClient();\n  return useMutation({\n")
        .append("    mutationFn: async (id: string) => (await fetch(`${")
        .append(pathConst)
        .append("}/${id}`, { method: 'DELETE' })).json(),\n")
        .append("    onSuccess: () => qc.invalidateQueries({ queryKey: ['")
        .append(key)
        .append("'] }),\n  });\n}\n");
  }
}
