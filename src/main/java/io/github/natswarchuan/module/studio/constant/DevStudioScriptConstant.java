package io.github.natswarchuan.module.studio.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * JavaScript runtime handlers and localized global script fragments for Developer Live Studio.
 *
 * <p>Separated from HTML/CSS markup constants to comply strictly with class size thresholds while
 * keeping interactive Studio scripts free of HTML attribute quote collisions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class DevStudioScriptConstant {

  private DevStudioScriptConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** JavaScript language switcher function persisted via NWVMC_LANG cookie and lang param. */
  public static final String JS_SWITCH_LANGUAGE =
      "function switchLanguage(lang) {"
          + " document.cookie = 'NWVMC_LANG=' + encodeURIComponent(lang) + ';path=/;max-age=31536000;SameSite=Lax';"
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

  /** JS global closing quote newline. */
  public static final String JS_GLOBAL_END = "';\n";

  /** Multilingual-aware interactive JS functions block with safe JSON preset & card handlers. */
  public static final String JS_INTERACTIVE_FUNCTIONS =
      "async function generateToken() {\n"
          + "  const badge = document.getElementById('jwtStatusBadge');\n"
          + "  badge.textContent = window.__STUDIO_MSG_GENERATING__;\n"
          + "  try {\n"
          + "    const res = await fetch('/api/v1/auth/token?username=studio-admin&role=ROLE_ADMIN', {\n"
          + "      method: 'POST',\n"
          + "      headers: { 'X-Language': window.__STUDIO_LANG__ }\n"
          + "    });\n"
          + "    const json = await res.json();\n"
          + "    const token = json.data ? json.data.token : '';\n"
          + "    document.getElementById('jwtTokenInput').value = token;\n"
          + "    document.getElementById('testOutput').textContent = window.__STUDIO_MSG_JWT_BANNER__ + '\\n\\n' + JSON.stringify(json, null, 2);\n"
          + "    badge.textContent = window.__STUDIO_MSG_JWT_ACTIVE__;\n"
          + "  } catch (err) {\n"
          + "    badge.textContent = window.__STUDIO_MSG_TOKEN_ERR__;\n"
          + "  }\n"
          + "}\n"
          + "function loadCreateProductPreset() {\n"
          + "  const samplePayload = JSON.stringify({\n"
          + "    skuCode: 'SKU-STUDIO-01',\n"
          + "    productName: 'Studio Quantum Laptop',\n"
          + "    category: 'COMPUTING',\n"
          + "    brand: 'NWVMC',\n"
          + "    vendorStoreCode: 'VND-001',\n"
          + "    retailPrice: 2499.99,\n"
          + "    b2bWholesalePrice: 1999.99,\n"
          + "    costPrice: 1499.99,\n"
          + "    active: true\n"
          + "  }, null, 2);\n"
          + "  loadPreset('POST', '/api/v1/product-catalogs', samplePayload);\n"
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
          + "  const url = document.getElementById('testInput').value;\n"
          + "  const bodyText = document.getElementById('testBody').value;\n"
          + "  const jwt = document.getElementById('jwtTokenInput').value;\n"
          + "  const out = document.getElementById('testOutput');\n"
          + "  out.textContent = window.__STUDIO_MSG_EXECUTING__ + ' ' + method + ' ' + url + ' ...';\n"
          + "  try {\n"
          + "    const headers = { 'Content-Type': 'application/json', 'X-Language': window.__STUDIO_LANG__ };\n"
          + "    if (jwt) { headers['Authorization'] = jwt.startsWith('Bearer ') ? jwt : ('Bearer ' + jwt); }\n"
          + "    const opts = { method: method, headers: headers };\n"
          + "    if (method !== 'GET' && method !== 'DELETE' && bodyText.trim()) { opts.body = bodyText; }\n"
          + "    const res = await fetch(url, opts);\n"
          + "    const text = await res.text();\n"
          + "    try { const json = JSON.parse(text); out.textContent = JSON.stringify(json, null, 2); }\n"
          + "    catch (e) { out.textContent = text; }\n"
          + "  } catch (err) {\n"
          + "    out.textContent = window.__STUDIO_MSG_ERROR__ + ' ' + err;\n"
          + "  }\n"
          + "}\n";
}
