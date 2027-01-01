package com.fullaicontr;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** JSON-RPC 2.0 Language Server Protocol (LSP) client wrapper for diagnostics and symbol navigation (g01). */
public final class LanguageServerClient {
    private LanguageServerClient() { }

    public static final class Diagnostic {
        public final int line;
        public final String message;

        public Diagnostic(int line, String message) {
            this.line = Math.max(1, line);
            this.message = message == null ? "" : message;
        }
    }

    public static String buildInitializeRequest(long id, String rootUri) {
        try {
            return new JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("method", "initialize")
                    .put("id", id)
                    .put("params", new JSONObject()
                            .put("rootUri", rootUri == null ? "" : rootUri)
                            .put("capabilities", new JSONObject()))
                    .toString();
        } catch (JSONException e) {
            return "";
        }
    }

    public static String buildDidOpenRequest(String uri, String languageId, String text) {
        try {
            return new JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("method", "textDocument/didOpen")
                    .put("params", new JSONObject()
                            .put("textDocument", new JSONObject()
                                    .put("uri", uri == null ? "" : uri)
                                    .put("languageId", languageId == null ? "java" : languageId)
                                    .put("version", 1)
                                    .put("text", text == null ? "" : text)))
                    .toString();
        } catch (JSONException e) {
            return "";
        }
    }

    public static List<Diagnostic> parsePublishDiagnostics(String jsonRpcNotification) {
        List<Diagnostic> diags = new ArrayList<>();
        if (jsonRpcNotification == null || jsonRpcNotification.trim().isEmpty()) return diags;
        try {
            JSONObject obj = new JSONObject(jsonRpcNotification);
            if (!"textDocument/publishDiagnostics".equals(obj.optString("method", ""))) return diags;
            JSONObject params = obj.optJSONObject("params");
            if (params == null) return diags;
            JSONArray diagnostics = params.optJSONArray("diagnostics");
            if (diagnostics == null) return diags;
            for (int i = 0; i < diagnostics.length(); i++) {
                JSONObject d = diagnostics.optJSONObject(i);
                if (d == null) continue;
                JSONObject range = d.optJSONObject("range");
                JSONObject start = range != null ? range.optJSONObject("start") : null;
                int line = start != null ? start.optInt("line", 0) + 1 : 1;
                String msg = d.optString("message", "").trim();
                diags.add(new Diagnostic(line, msg));
            }
        } catch (Exception ignored) { }
        return diags;
    }
}
