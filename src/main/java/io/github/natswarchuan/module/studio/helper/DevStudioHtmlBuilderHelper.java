package io.github.natswarchuan.module.studio.helper;

import io.github.natswarchuan.module.schema.constant.SchemaConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper constructing the dark-themed, zero-dependency Developer Live Studio HTML interface.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
@RequiredArgsConstructor
public final class DevStudioHtmlBuilderHelper {

  /**
   * Builds the complete Developer Live Studio HTML page.
   *
   * @param controllers list of controller metadata entries (path to entity class name)
   * @return full HTML string
   */
  public String buildStudioHtml(final Map<String, String> controllers) {
    final StringBuilder sb = new StringBuilder();
    appendHtmlHeader(sb);
    appendBodyStart(sb);
    appendNavbar(sb);
    appendMainContainerStart(sb);
    appendControllerCards(sb, controllers);
    appendInteractiveTesterSection(sb);
    appendMainContainerEnd(sb);
    appendScriptSection(sb);
    appendHtmlFooter(sb);
    return sb.toString();
  }

  /**
   * Appends HTML document head and inline CSS styling.
   *
   * @param sb destination buffer
   */
  public void appendHtmlHeader(final StringBuilder sb) {
    sb.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">");
    sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
    sb.append("<title>").append(DevStudioConstant.STUDIO_TITLE).append("</title>");
    sb.append("<style>");
    sb.append("body{margin:0;padding:0;background:#090d16;color:#f1f5f9;font-family:").append(DevStudioConstant.CSS_FONT_FAMILY).append(";}");
    sb.append(".navbar{background:#0f172a;border-bottom:1px solid #1e293b;padding:1rem 2rem;display:flex;align-items:center;justify-content:space-between;}");
    sb.append(".brand{display:flex;align-items:center;gap:0.75rem;}");
    sb.append(".logo{background:linear-gradient(135deg,#10b981,#059669);color:#fff;font-weight:800;font-size:1.1rem;padding:0.4rem 0.8rem;border-radius:8px;}");
    sb.append(".badge-online{background:rgba(16,185,129,0.15);color:#34d399;border:1px solid rgba(16,185,129,0.3);padding:0.25rem 0.6rem;border-radius:9999px;font-size:0.75rem;font-weight:600;}");
    sb.append(".container{max-width:1200px;margin:2rem auto;padding:0 1.5rem;}");
    sb.append(".grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(350px,1fr));gap:1.5rem;margin-bottom:2.5rem;}");
    sb.append(".card{background:#0f172a;border:1px solid #1e293b;border-radius:12px;padding:1.5rem;box-shadow:0 4px 6px -1px rgba(0,0,0,0.1);transition:border-color 0.2s;}");
    sb.append(".card:hover{border-color:#10b981;}");
    sb.append(".btn{display:inline-flex;align-items:center;gap:0.4rem;padding:0.4rem 0.8rem;border-radius:6px;font-size:0.8rem;font-weight:600;text-decoration:none;transition:all 0.15s;}");
    sb.append(".btn-primary{background:#10b981;color:#fff;} .btn-primary:hover{background:#059669;}");
    sb.append(".btn-secondary{background:#1e293b;color:#94a3b8;border:1px solid #334155;} .btn-secondary:hover{color:#fff;border-color:#64748b;}");
    sb.append(".tester-box{background:#0f172a;border:1px solid #1e293b;border-radius:12px;padding:1.5rem;}");
    sb.append("pre{background:#030712;padding:1rem;border-radius:8px;overflow-x:auto;font-size:0.85rem;color:#38bdf8;border:1px solid #1f2937;}");
    sb.append("input{background:#030712;border:1px solid #334155;color:#fff;padding:0.6rem 1rem;border-radius:6px;width:60%;font-size:0.9rem;}");
    sb.append("</style></head>");
  }

  /**
   * Appends opening body tag.
   *
   * @param sb destination buffer
   */
  public void appendBodyStart(final StringBuilder sb) {
    sb.append("<body>");
  }

  /**
   * Appends studio top navigation bar.
   *
   * @param sb destination buffer
   */
  public void appendNavbar(final StringBuilder sb) {
    sb.append("<div class=\"navbar\">");
    sb.append("<div class=\"brand\">");
    sb.append("<span class=\"logo\">NWVMC</span>");
    sb.append("<div>");
    sb.append("<div style=\"font-weight:700;font-size:1.1rem;\">").append(DevStudioConstant.STUDIO_TITLE).append("</div>");
    sb.append("<div style=\"font-size:0.8rem;color:#94a3b8;\">").append(DevStudioConstant.STUDIO_TAGLINE).append("</div>");
    sb.append("</div></div>");
    sb.append("<div style=\"display:flex;align-items:center;gap:1rem;\">");
    sb.append("<span class=\"badge-online\">● ").append(DevStudioConstant.STUDIO_STATUS_ONLINE).append("</span>");
    sb.append("<a href=\"").append(DevStudioConstant.URL_SWAGGER_UI).append("\" class=\"btn btn-secondary\" target=\"_blank\">").append(DevStudioConstant.BTN_OPEN_SWAGGER).append("</a>");
    sb.append("<a href=\"").append(DevStudioConstant.URL_TELEMETRY).append("\" class=\"btn btn-secondary\" target=\"_blank\">").append(DevStudioConstant.BTN_OPEN_TELEMETRY).append("</a>");
    sb.append("</div></div>");
  }

  /**
   * Appends opening container div.
   *
   * @param sb destination buffer
   */
  public void appendMainContainerStart(final StringBuilder sb) {
    sb.append("<div class=\"container\">");
    sb.append("<h2 style=\"margin-top:0;font-size:1.5rem;font-weight:700;\">Active Controller Proxies & Endpoints</h2>");
    sb.append("<div class=\"grid\">");
  }

  /**
   * Appends individual cards for each registered auto-rest controller.
   *
   * @param sb destination buffer
   * @param controllers map of path to entity class name
   */
  public void appendControllerCards(final StringBuilder sb, final Map<String, String> controllers) {
    if (Objects.isNull(controllers)) {
      return;
    }
    for (final Map.Entry<String, String> entry : controllers.entrySet()) {
      final String path = entry.getKey();
      final String entityName = entry.getValue();

      sb.append("<div class=\"card\">");
      sb.append("<div style=\"display:flex;justify-content:space-between;align-items:center;margin-bottom:0.75rem;\">");
      sb.append("<span style=\"font-weight:700;font-size:1.1rem;color:#fff;\">").append(entityName).append("</span>");
      sb.append("<span style=\"font-size:0.75rem;font-family:monospace;color:#10b981;background:rgba(16,185,129,0.1);padding:0.2rem 0.5rem;border-radius:4px;\">36 Endpoints</span>");
      sb.append("</div>");

      sb.append("<div style=\"font-family:monospace;font-size:0.85rem;color:#38bdf8;margin-bottom:1rem;\">").append(path).append("</div>");

      sb.append("<div style=\"display:flex;flex-wrap:wrap;gap:0.5rem;\">");
      sb.append("<a href=\"").append(path).append("\" class=\"btn btn-secondary\" target=\"_blank\">Query Page</a>");
      sb.append("<a href=\"").append(path).append("/health\" class=\"btn btn-secondary\" target=\"_blank\">Health Check</a>");
      sb.append("<a href=\"").append(path).append(SchemaConstant.PATH_SCHEMA_TYPESCRIPT).append("\" class=\"btn btn-primary\" target=\"_blank\">TypeScript</a>");
      sb.append("<a href=\"").append(path).append(SchemaConstant.PATH_SCHEMA_JSON).append("\" class=\"btn btn-secondary\" target=\"_blank\">JSON Schema</a>");
      sb.append("</div>");
      sb.append("</div>");
    }
  }

  /**
   * Appends the interactive live query tester box.
   *
   * @param sb destination buffer
   */
  public void appendInteractiveTesterSection(final StringBuilder sb) {
    sb.append("</div>"); // Close grid
    sb.append("<div class=\"tester-box\">");
    sb.append("<h3 style=\"margin-top:0;font-size:1.2rem;font-weight:700;\">Live In-Browser API Tester</h3>");
    sb.append("<p style=\"font-size:0.85rem;color:#94a3b8;margin-bottom:1rem;\">Authenticate with 1-click JWT, select any subsystem preset or enter any endpoint path to execute real HTTP requests:</p>");
    sb.append("<div style=\"display:flex;flex-wrap:wrap;gap:0.5rem;margin-bottom:1rem;\">");
    sb.append("<button id=\"btnGenJwt\" onclick=\"generateToken()\" class=\"btn btn-primary\" style=\"border:none;cursor:pointer;\">1. Generate Admin JWT Token</button>");
    sb.append("<input id=\"jwtTokenInput\" type=\"text\" placeholder=\"Bearer JWT Token (auto-filled on click)\" style=\"width:45%;\" />");
    sb.append("<span id=\"jwtStatusBadge\" style=\"font-size:0.8rem;color:#34d399;align-self:center;\"></span>");
    sb.append("</div>");
    sb.append("<div style=\"display:flex;flex-wrap:wrap;gap:0.5rem;margin-bottom:1rem;\">");
    sb.append("<button id=\"presetCustomizers\" onclick=\"loadPreset('GET','/api/v1/system/customizers','')\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">7-Group SPI Telemetry</button>");
    sb.append("<button id=\"presetCircuitBreakers\" onclick=\"loadPreset('GET','/api/v1/system/resilience/circuit-breakers','')\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">CircuitBreaker Telemetry</button>");
    sb.append("<button id=\"presetDbHealth\" onclick=\"loadPreset('GET','/api/v1/system/databases/health','')\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">Multi-DB Health</button>");
    sb.append("<button id=\"presetTrace\" onclick=\"loadPreset('GET','/api/v1/system/trace-context','')\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">UUIDv7 Trace Context</button>");
    sb.append("<button id=\"presetGraphqlSchema\" onclick=\"loadPreset('GET','/api/v1/graphql/schema','')\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">GraphQL SDL Schema</button>");
    sb.append("<button id=\"presetProducts\" onclick=\"loadPreset('GET','/api/v1/product-catalogs','')\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">List ProductCatalogs</button>");
    sb.append("<button id=\"presetCreateProduct\" onclick=\"loadPreset('POST','/api/v1/product-catalogs','{\\\"skuCode\\\":\\\"SKU-STUDIO-01\\\",\\\"productName\\\":\\\"Studio Quantum Laptop\\\",\\\"category\\\":\\\"COMPUTING\\\",\\\"brand\\\":\\\"NWVMC\\\",\\\"vendorStoreCode\\\":\\\"VND-001\\\",\\\"retailPrice\\\":2499.99,\\\"b2bWholesalePrice\\\":1999.99,\\\"costPrice\\\":1499.99,\\\"active\\\":true}')\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">Create ProductCatalog (POST)</button>");
    sb.append("<button id=\"presetPolicy\" onclick=\"loadPreset('GET','/api/v1/subscription-contracts/policy-summary','')\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">Human Policy Summary</button>");
    sb.append("</div>");
    sb.append("<div style=\"display:flex;gap:0.75rem;margin-bottom:0.75rem;\">");
    sb.append("<select id=\"httpMethodSelect\" style=\"background:#030712;border:1px solid #334155;color:#38bdf8;padding:0.6rem;border-radius:6px;font-weight:700;\"><option value=\"GET\">GET</option><option value=\"POST\">POST</option><option value=\"PUT\">PUT</option><option value=\"PATCH\">PATCH</option><option value=\"DELETE\">DELETE</option></select>");
    sb.append("<input id=\"testInput\" type=\"text\" value=\"/api/v1/system/customizers\" placeholder=\"e.g. /api/v1/product-catalogs\" />");
    sb.append("<button id=\"btnExecuteQuery\" onclick=\"runTest()\" class=\"btn btn-primary\" style=\"border:none;cursor:pointer;\">Execute Query</button>");
    sb.append("</div>");
    sb.append("<div style=\"margin-bottom:1rem;\">");
    sb.append("<textarea id=\"testBody\" rows=\"3\" placeholder=\"Optional JSON Request Body for POST / PUT / PATCH\" style=\"width:97%;background:#030712;border:1px solid #334155;color:#e2e8f0;padding:0.6rem;border-radius:6px;font-family:monospace;font-size:0.85rem;\"></textarea>");
    sb.append("</div>");
    sb.append("<pre id=\"testOutput\">Click 'Execute Query' to inspect response payload in real time...</pre>");
    sb.append("</div>");
  }

  /**
   * Appends closing container div.
   *
   * @param sb destination buffer
   */
  public void appendMainContainerEnd(final StringBuilder sb) {
    sb.append("</div>");
  }

  /**
   * Appends browser JavaScript code for handling live interactive testing.
   *
   * @param sb destination buffer
   */
  public void appendScriptSection(final StringBuilder sb) {
    sb.append("<script>");
    sb.append("async function generateToken() {");
    sb.append("  const badge = document.getElementById('jwtStatusBadge');");
    sb.append("  badge.textContent = 'Generating...';");
    sb.append("  try {");
    sb.append("    const res = await fetch('/api/v1/auth/token?username=studio-admin&role=ROLE_ADMIN', { method: 'POST' });");
    sb.append("    const json = await res.json();");
    sb.append("    const token = json.data && (json.data.token || json.data.accessToken) ? (json.data.token || json.data.accessToken) : '';");
    sb.append("    document.getElementById('jwtTokenInput').value = token;");
    sb.append("    document.getElementById('testOutput').textContent = JSON.stringify(json, null, 2);");
    sb.append("    badge.textContent = '✓ JWT Active (ROLE_ADMIN)';");
    sb.append("  } catch(err) { badge.textContent = 'Token error: ' + err.message; }");
    sb.append("}");
    sb.append("function loadPreset(method, url, body) {");
    sb.append("  document.getElementById('httpMethodSelect').value = method;");
    sb.append("  document.getElementById('testInput').value = url;");
    sb.append("  document.getElementById('testBody').value = body || '';");
    sb.append("  runTest();");
    sb.append("}");
    sb.append("async function runTest() {");
    sb.append("  const method = document.getElementById('httpMethodSelect') ? document.getElementById('httpMethodSelect').value : 'GET';");
    sb.append("  const url = document.getElementById('testInput').value;");
    sb.append("  const bodyText = document.getElementById('testBody') ? document.getElementById('testBody').value.trim() : '';");
    sb.append("  const jwt = document.getElementById('jwtTokenInput') ? document.getElementById('jwtTokenInput').value.trim() : '';");
    sb.append("  const out = document.getElementById('testOutput');");
    sb.append("  out.textContent = 'Executing ' + method + ' ' + url + '...';");
    sb.append("  try {");
    sb.append("    const headers = { 'Content-Type': 'application/json' };");
    sb.append("    if (jwt) { headers['Authorization'] = jwt.startsWith('Bearer ') ? jwt : ('Bearer ' + jwt); }");
    sb.append("    const opts = { method: method, headers: headers };");
    sb.append("    if (method !== 'GET' && method !== 'DELETE' && bodyText.length > 0) { opts.body = bodyText; }");
    sb.append("    const res = await fetch(url, opts);");
    sb.append("    const text = await res.text();");
    sb.append("    try { const json = JSON.parse(text); out.textContent = JSON.stringify(json, null, 2); }");
    sb.append("    catch(e) { out.textContent = text; }");
    sb.append("  } catch(err) { out.textContent = 'Error: ' + err.message; }");
    sb.append("}");
    sb.append("</script>");
  }

  /**
   * Appends closing body and html tags.
   *
   * @param sb destination buffer
   */
  public void appendHtmlFooter(final StringBuilder sb) {
    sb.append("</body></html>");
  }
}

