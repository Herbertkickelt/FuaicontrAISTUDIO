package com.fullaicontr;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import com.fullaicontr.tools.CustomTool;
import java.util.ArrayList;
import java.util.List;

/** Model Context Protocol (MCP) JSON-RPC 2.0 client gateway for external tools (g10). */
public final class McpToolGateway {
    private McpToolGateway() { }

    public static String buildListToolsRequest(long id) {
        try {
            return new JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("method", "tools/list")
                    .put("id", id)
                    .put("params", new JSONObject())
                    .toString();
        } catch (JSONException e) {
            return "";
        }
    }

    public static String buildCallToolRequest(long id, String toolName, JSONObject arguments) {
        try {
            return new JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("method", "tools/call")
                    .put("id", id)
                    .put("params", new JSONObject()
                            .put("name", toolName == null ? "" : toolName)
                            .put("arguments", arguments == null ? new JSONObject() : arguments))
                    .toString();
        } catch (JSONException e) {
            return "";
        }
    }

    public static List<CustomTool> parseToolsResponse(String jsonRpcResponse) {
        List<CustomTool> tools = new ArrayList<>();
        if (jsonRpcResponse == null || jsonRpcResponse.trim().isEmpty()) return tools;
        try {
            JSONObject resp = new JSONObject(jsonRpcResponse);
            JSONObject result = resp.optJSONObject("result");
            if (result == null) return tools;
            JSONArray arr = result.optJSONArray("tools");
            if (arr == null) return tools;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject tObj = arr.optJSONObject(i);
                if (tObj == null) continue;
                String name = tObj.optString("name", "").trim();
                String desc = tObj.optString("description", "").trim();
                if (!CustomTool.isValidName(name)) continue;
                tools.add(new CustomTool(name, desc, "mcp:" + name, new java.util.LinkedHashMap<>(), true));
            }
        } catch (Exception ignored) { }
        return tools;
    }
}
