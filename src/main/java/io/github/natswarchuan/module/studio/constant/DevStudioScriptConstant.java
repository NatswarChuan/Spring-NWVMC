package io.github.natswarchuan.module.studio.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * JavaScript runtime handlers and localized global script fragments for Developer Live Studio.
 *
 * <p>Separated from HTML/CSS markup constants to comply strictly with class size thresholds while
 * keeping interactive Studio scripts free of HTML attribute quote collisions.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-15
 */
public final class DevStudioScriptConstant {

  private DevStudioScriptConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** JavaScript language switcher function persisted via NWVMC_LANG cookie and lang param. */
  public static final String JS_SWITCH_LANGUAGE =
      "function switchLanguage(lang) {"
          + " document.cookie = 'NWVMC_LANG=' + encodeURIComponent(lang)"
          + " + ';path=/;max-age=31536000;SameSite=Lax';"
          + " const nextUrl = new URL(window.location.href);"
          + " nextUrl.searchParams.set('lang', lang);"
          + " window.location.href = nextUrl.toString();"
          + " }\n";

  /** Localized JS global variable assignments prefix. */
  public static final String JS_GLOBALS_PREFIX = "window.__STUDIO_LANG__ = '";

  /** JS global separator before generating msg. */
  public static final String JS_GLOBAL_GENERATING = "';\nwindow.__STUDIO_MSG_GENERATING__ = '";

  /** JS global separator before JWT active msg. */
  public static final String JS_GLOBAL_JWT_ACTIVE = "';\nwindow.__STUDIO_MSG_JWT_ACTIVE__ = '";

  /** JS global separator before JWT banner msg. */
  public static final String JS_GLOBAL_JWT_BANNER = "';\nwindow.__STUDIO_MSG_JWT_BANNER__ = '";

  /** JS global separator before token error msg. */
  public static final String JS_GLOBAL_TOKEN_ERR = "';\nwindow.__STUDIO_MSG_TOKEN_ERR__ = '";

  /** JS global separator before executing msg. */
  public static final String JS_GLOBAL_EXECUTING = "';\nwindow.__STUDIO_MSG_EXECUTING__ = '";

  /** JS global separator before error msg. */
  public static final String JS_GLOBAL_ERROR = "';\nwindow.__STUDIO_MSG_ERROR__ = '";

  /** JS global separator before clipboard copy confirmation msg. */
  public static final String JS_GLOBAL_COPIED = "';\nwindow.__STUDIO_MSG_COPIED__ = '";

  /** JS global assignment for dynamically discovered primary resource base path. */
  public static final String JS_GLOBAL_PRIMARY_PATH = "window.__STUDIO_PRIMARY_PATH__ = '";

  /** JS global closing quote newline. */
  public static final String JS_GLOBAL_END = "';\n";

  /** Multilingual-aware interactive JS functions block with HTTP status verification &amp; presets. */
  public static final String JS_INTERACTIVE_FUNCTIONS =
      "async function generateToken() {\n"
          + "  const badge = document.getElementById('jwtStatusBadge');\n"
          + "  const out = document.getElementById('testOutput');\n"
          + "  badge.textContent = window.__STUDIO_MSG_GENERATING__;\n"
          + "  try {\n"
          + "    const res = await fetch('/api/v1/auth/token?username=studio-admin&role=ROLE_ADMIN',"
          + " {\n"
          + "      method: 'POST',\n"
          + "      headers: { 'X-Language': window.__STUDIO_LANG__ }\n"
          + "    });\n"
          + "    const rawText = await res.text();\n"
          + "    if (!res.ok) {\n"
          + "      badge.textContent = window.__STUDIO_MSG_TOKEN_ERR__ + ' (HTTP ' + res.status"
          + " + ')';\n"
          + "      out.textContent = 'HTTP ' + res.status + ' ' + window.__STUDIO_MSG_TOKEN_ERR__"
          + " + '\\n\\n' + rawText;\n"
          + "      return;\n"
          + "    }\n"
          + "    const json = JSON.parse(rawText);\n"
          + "    const token = json.data ? json.data.token : '';\n"
          + "    document.getElementById('jwtTokenInput').value = token;\n"
          + "    out.textContent = window.__STUDIO_MSG_JWT_BANNER__ + '\\n\\n' + JSON.stringify(json,"
          + " null, 2);\n"
          + "    badge.textContent = window.__STUDIO_MSG_JWT_ACTIVE__;\n"
          + "  } catch (err) {\n"
          + "    badge.textContent = window.__STUDIO_MSG_TOKEN_ERR__;\n"
          + "    out.textContent = window.__STUDIO_MSG_TOKEN_ERR__ + ' ' + err;\n"
          + "  }\n"
          + "}\n"
          + "async function loadCreateProductPreset() {\n"
          + "  const targetPath = window.__STUDIO_PRIMARY_PATH__ || '/api/v1/system/customizers';\n"
          + "  const jwt = (document.getElementById('jwtTokenInput').value || '').trim();\n"
          + "  let payloadObj = {};\n"
          + "  try {\n"
          + "    const headers = jwt ? { 'Authorization': jwt.startsWith('Bearer ') ? jwt : ('Bearer ' + jwt) } : {};\n"
          + "    const res = await fetch(targetPath + '/schema/json', { headers: headers });\n"
          + "    if (res.status === 401 || res.status === 403) {\n"
          + "      const out = document.getElementById('testOutput');\n"
          + "      if (out) { out.textContent = 'HTTP ' + res.status + ' — Generate or paste a Bearer JWT before loading schema presets.'; }\n"
          + "      return;\n"
          + "    }\n"
          + "    if (res.ok) {\n"
          + "      const schemaJson = await res.json();\n"
          + "      const schema = schemaJson && schemaJson.data ? schemaJson.data : schemaJson;\n"
          + "      const props = schema && schema.properties ? schema.properties : {};\n"
          + "      const reqList = schema && Array.isArray(schema.required) ? schema.required : Object.keys(props);\n"
          + "      reqList.forEach(function (k) {\n"
          + "        if (!props[k] || props[k].readOnly) { return; }\n"
          + "        const p = props[k];\n"
          + "        const t = p.type;\n"
          + "        if (Array.isArray(p.enum) && p.enum.length > 0) { payloadObj[k] = p.enum[0]; return; }\n"
          + "        if (p.format === 'email') { payloadObj[k] = 'user@example.com'; return; }\n"
          + "        if (p.format === 'date-time') { payloadObj[k] = '2026-12-28T00:00:00Z'; return; }\n"
          + "        if (p.format === 'date') { payloadObj[k] = '2026-12-28'; return; }\n"
          + "        payloadObj[k] = t === 'integer' || t === 'number' ? 1 : (t === 'boolean' ? true : 'sample');\n"
          + "      });\n"
          + "    }\n"
          + "  } catch (e) { payloadObj = {}; }\n"
          + "  loadPreset('POST', targetPath, JSON.stringify(payloadObj, null, 2));\n"
          + "}\n"
          + "function loadCreatePrimaryPreset() {\n"
          + "  loadCreateProductPreset();\n"
          + "}\n"
          + "function executeStudioLink(evt, targetUrl) {\n"
          + "  if (evt) { evt.preventDefault(); }\n"
          + "  loadPreset('GET', targetUrl, '');\n"
          + "  const panel = document.getElementById('testOutput');\n"
          + "  if (panel) { panel.scrollIntoView({ behavior: 'smooth', block: 'center' }); }\n"
          + "  return false;\n"
          + "}\n"
          + "function loadPreset(method, url, body) {\n"
          + "  document.getElementById('httpMethodSelect').value = method;\n"
          + "  document.getElementById('testInput').value = url;\n"
          + "  document.getElementById('testBody').value = body || '';\n"
          + "  runTest();\n"
          + "}\n"
          + "async function runTest() {\n"
          + "  const method = document.getElementById('httpMethodSelect').value;\n"
          + "  const url = (document.getElementById('testInput').value || '').trim();\n"
          + "  const bodyText = document.getElementById('testBody').value;\n"
          + "  const jwt = (document.getElementById('jwtTokenInput').value || '').trim();\n"
          + "  const out = document.getElementById('testOutput');\n"
          + "  if (!url.startsWith('/') || url.startsWith('//')) {\n"
          + "    out.textContent = window.__STUDIO_MSG_ERROR__ + ' Same-origin relative path required';\n"
          + "    return;\n"
          + "  }\n"
          + "  out.textContent = window.__STUDIO_MSG_EXECUTING__ + ' ' + method + ' ' + url + ' ...';\n"
          + "  try {\n"
          + "    const headers = { 'Content-Type': 'application/json', 'X-Language':"
          + " window.__STUDIO_LANG__ };\n"
          + "    if (jwt) { headers['Authorization'] = jwt.startsWith('Bearer ') ? jwt :"
          + " ('Bearer ' + jwt); }\n"
          + "    const opts = { method: method, headers: headers };\n"
          + "    if (method !== 'GET' && method !== 'DELETE' && bodyText.trim()) { opts.body ="
          + " bodyText; }\n"
          + "    const res = await fetch(url, opts);\n"
          + "    const text = await res.text();\n"
          + "    let statusTag = '';\n"
          + "    if (!res.ok) { statusTag = ' [' + window.__STUDIO_MSG_ERROR__ + ']'; }\n"
          + "    const statusPrefix = 'HTTP ' + res.status + statusTag + '\\n\\n';\n"
          + "    try { const json = JSON.parse(text); out.textContent = statusPrefix +"
          + " JSON.stringify(json, null, 2); }\n"
          + "    catch (e) { out.textContent = statusPrefix + text; }\n"
          + "  } catch (err) {\n"
          + "    out.textContent = window.__STUDIO_MSG_ERROR__ + ' ' + err;\n"
          + "  }\n"
          + "}\n"
          + "function shellQuote(val) {\n"
          + "  return \"'\" + String(val).replace(/'/g, \"'\\\\''\") + \"'\";\n"
          + "}\n"
          + "function announceCopyResult(btnId, ok, errDetail) {\n"
          + "  const toast = document.getElementById('studioCopyToast');\n"
          + "  const msg = ok ? (window.__STUDIO_MSG_COPIED__ || 'Copied!') : ((window.__STUDIO_MSG_ERROR__ || 'Copy failed') + (errDetail ? ': ' + errDetail : ''));\n"
          + "  if (toast) {\n"
          + "    toast.textContent = msg;\n"
          + "    toast.classList.toggle('is-error', !ok);\n"
          + "  }\n"
          + "  const btn = document.getElementById(btnId);\n"
          + "  if (!btn || !ok) { return; }\n"
          + "  const prev = btn.getAttribute('data-orig') || btn.textContent;\n"
          + "  btn.setAttribute('data-orig', prev);\n"
          + "  btn.textContent = msg;\n"
          + "  setTimeout(function () { btn.textContent = prev; }, 1600);\n"
          + "}\n"
          + "function writeTextWithFallback(text, btnId) {\n"
          + "  if (!text) { announceCopyResult(btnId, false, 'empty'); return; }\n"
          + "  if (navigator.clipboard && window.isSecureContext) {\n"
          + "    navigator.clipboard.writeText(text).then(function () { announceCopyResult(btnId, true, ''); }).catch(function (err) { fallbackCopyExec(text, btnId, err); });\n"
          + "    return;\n"
          + "  }\n"
          + "  fallbackCopyExec(text, btnId, '');\n"
          + "}\n"
          + "function fallbackCopyExec(text, btnId, priorErr) {\n"
          + "  try {\n"
          + "    const ta = document.createElement('textarea');\n"
          + "    ta.value = text; ta.setAttribute('readonly', ''); ta.style.position = 'fixed'; ta.style.opacity = '0';\n"
          + "    document.body.appendChild(ta); ta.select();\n"
          + "    const ok = document.execCommand && document.execCommand('copy');\n"
          + "    document.body.removeChild(ta);\n"
          + "    announceCopyResult(btnId, !!ok, ok ? '' : String(priorErr || 'clipboard unavailable'));\n"
          + "  } catch (ex) { announceCopyResult(btnId, false, String(ex)); }\n"
          + "}\n"
          + "function copyToken() {\n"
          + "  const token = document.getElementById('jwtTokenInput').value || '';\n"
          + "  writeTextWithFallback(token, 'btnCopyToken');\n"
          + "}\n"
          + "function copyCurl() {\n"
          + "  const method = document.getElementById('httpMethodSelect').value || 'GET';\n"
          + "  const url = (document.getElementById('testInput').value || '').trim();\n"
          + "  if (!url.startsWith('/') || url.startsWith('//')) { announceCopyResult('btnCopyCurl', false, 'relative same-origin path required'); return; }\n"
          + "  const body = (document.getElementById('testBody').value || '').trim();\n"
          + "  const rawJwt = (document.getElementById('jwtTokenInput').value || '').trim();\n"
          + "  const jwt = rawJwt.startsWith('Bearer ') ? rawJwt : (rawJwt ? 'Bearer ' + rawJwt : '');\n"
          + "  let cmd = 'curl -X ' + shellQuote(method) + ' ' + shellQuote(window.location.origin + url);\n"
          + "  if (window.__STUDIO_LANG__) { cmd += ' -H ' + shellQuote('X-Language: ' + window.__STUDIO_LANG__); }\n"
          + "  if (jwt) { cmd += ' -H ' + shellQuote('Authorization: ' + jwt); }\n"
          + "  if (body && method !== 'GET' && method !== 'DELETE') {\n"
          + "    cmd += ' -H ' + shellQuote('Content-Type: application/json') + ' -d ' + shellQuote(body);\n"
          + "  }\n"
          + "  cmd += ' # POSIX shell; in PowerShell 5.1 invoke curl.exe';\n"
          + "  writeTextWithFallback(cmd, 'btnCopyCurl');\n"
          + "}\n";
}
