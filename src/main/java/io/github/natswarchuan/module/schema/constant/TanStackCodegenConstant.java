package io.github.natswarchuan.module.schema.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Emitted TypeScript template snippets for {@code @tanstack/react-query} v5 code generation.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public final class TanStackCodegenConstant {

  private TanStackCodegenConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Import statement targeting TanStack Query v5 hooks. */
  public static final String TS_IMPORT_TANSTACK =
      "import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';\n";

  /** Prefix importing generated entity types from sibling {@code ./typescript} schema output. */
  public static final String TS_IMPORT_TYPE_PREFIX = "import type { ";

  /** Suffix referencing sibling {@code ./typescript} module matching {@code /schema/typescript}. */
  public static final String TS_IMPORT_TYPE_SUFFIX = " } from './typescript';\n\n";

  /** Inline TypeScript request options and error-checking fetch helper preamble. */
  public static final String TS_REQUEST_PREAMBLE =
      "export interface RequestOptions {\n"
          + "  headers?: Record<string, string>;\n"
          + "  signal?: AbortSignal;\n"
          + "}\n\n"
          + "export interface PagePayload<T> {\n"
          + "  content: T[];\n"
          + "  pageNumber: number;\n"
          + "  pageSize: number;\n"
          + "  totalElements: number;\n"
          + "  totalPages: number;\n"
          + "  hasNext: boolean;\n"
          + "  nextCursorId?: string;\n"
          + "}\n\n"
          + "export interface ApiEnvelope<T> {\n"
          + "  code?: string;\n"
          + "  message?: string;\n"
          + "  data: T;\n"
          + "}\n\n"
          + "async function requestJson<T>(url: string, init: RequestInit, options?: RequestOptions): Promise<T> {\n"
          + "  const headers: Record<string, string> = {\n"
          + "    'Content-Type': 'application/json',\n"
          + "    ...(options?.headers ?? {}),\n"
          + "  };\n"
          + "  const res = await fetch(url, { ...init, headers, signal: options?.signal ?? init.signal });\n"
          + "  if (!res.ok) {\n"
          + "    const body = await res.text();\n"
          + "    throw new Error(`HTTP ${res.status}: ${body || res.statusText}`);\n"
          + "  }\n"
          + "  return (await res.json()) as T;\n"
          + "}\n\n";

  /** Base path export constant prefix. */
  public static final String TS_EXPORT_CONST = "export const ";

  /** Suffix for generated entity base path constant identifier. */
  public static final String TS_BASE_PATH_SUFFIX = "_BASE_PATH";

  /** Assignment operator opening single-quoted TS string literal. */
  public static final String TS_ASSIGN_QUOTE = " = '";

  /** Statement terminator closing single-quoted TS string literal. */
  public static final String TS_CLOSE_QUOTE_SEMI = "';\n\n";

  /** Default base path fallback when entity class name is empty. */
  public static final String TS_DEFAULT_BASE_PATH = "/api/v1";

  /** Regex matching characters unsafe inside TypeScript constant identifiers. */
  public static final String REGEX_NON_IDENTIFIER = "[^a-zA-Z0-9]+";

  /** Format template for {@code use<Entity>List} and {@code use<Entity>ById} hooks. */
  public static final String TS_QUERY_HOOKS_TEMPLATE =
      "export function use%1$sList(page = 0, size = 20, options?: RequestOptions) {\n"
          + "  return useQuery({\n"
          + "    queryKey: ['%2$s', 'list', page, size],\n"
          + "    queryFn: ({ signal }) => requestJson<ApiEnvelope<PagePayload<%1$s>>>(`${%3$s}?page=${page}&size=${size}`, { signal }, options),\n"
          + "  });\n}\n\n"
          + "export function use%1$sById(id: string, options?: RequestOptions) {\n"
          + "  return useQuery({\n"
          + "    queryKey: ['%2$s', 'detail', id],\n"
          + "    enabled: Boolean(id),\n"
          + "    queryFn: ({ signal }) => requestJson<ApiEnvelope<%1$s>>(`${%3$s}/${encodeURIComponent(id)}`, { signal }, options),\n"
          + "  });\n}\n\n";

  /** Format template for create/update/delete TanStack Query mutation hooks. */
  public static final String TS_MUTATION_HOOKS_TEMPLATE =
      "export function useCreate%1$s(options?: RequestOptions) {\n"
          + "  const qc = useQueryClient();\n"
          + "  return useMutation({\n"
          + "    mutationFn: (body: Partial<%1$s>) => requestJson<ApiEnvelope<%1$s>>(%3$s, { method: 'POST', body: JSON.stringify(body) }, options),\n"
          + "    onSuccess: () => qc.invalidateQueries({ queryKey: ['%2$s'] }),\n"
          + "  });\n}\n\n"
          + "export function useUpdate%1$s(options?: RequestOptions) {\n"
          + "  const qc = useQueryClient();\n"
          + "  return useMutation({\n"
          + "    mutationFn: ({ id, body }: { id: string; body: Partial<%1$s> }) => requestJson<ApiEnvelope<%1$s>>(`${%3$s}/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(body) }, options),\n"
          + "    onSuccess: () => qc.invalidateQueries({ queryKey: ['%2$s'] }),\n"
          + "  });\n}\n\n"
          + "export function useDelete%1$s(options?: RequestOptions) {\n"
          + "  const qc = useQueryClient();\n"
          + "  return useMutation({\n"
          + "    mutationFn: (id: string) => requestJson<ApiEnvelope<void>>(`${%3$s}/${encodeURIComponent(id)}`, { method: 'DELETE' }, options),\n"
          + "    onSuccess: () => qc.invalidateQueries({ queryKey: ['%2$s'] }),\n"
          + "  });\n}\n";

  /** Single-backslash escape target replaced during TS path literal escaping. */
  public static final String LITERAL_BACKSLASH = "\\";

  /** Double-backslash replacement for TS path literal escaping. */
  public static final String ESCAPED_BACKSLASH = "\\\\";

  /** Single-quote escape target replaced during TS path literal escaping. */
  public static final String LITERAL_SINGLE_QUOTE = "'";

  /** Escaped single-quote replacement for TS path literal escaping. */
  public static final String ESCAPED_SINGLE_QUOTE = "\\'";
}
