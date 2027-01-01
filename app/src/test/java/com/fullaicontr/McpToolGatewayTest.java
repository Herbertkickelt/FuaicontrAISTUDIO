package com.fullaicontr;

import org.json.JSONObject;
import org.junit.Test;
import java.util.List;
import com.fullaicontr.tools.CustomTool;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class McpToolGatewayTest {
    @Test
    public void buildsJsonRpcRequestsAndParsesToolsList() throws Exception {
        String req = McpToolGateway.buildListToolsRequest(42L);
        assertTrue(req.contains("\"method\":\"tools/list\""));
        assertTrue(req.contains("\"id\":42"));

        String callReq = McpToolGateway.buildCallToolRequest(43L, "fetch_url", new JSONObject().put("url", "https://example.com"));
        assertTrue(callReq.contains("\"method\":\"tools/call\""));
        assertTrue(callReq.contains("fetch_url"));

        String response = "{\"jsonrpc\":\"2.0\",\"id\":42,\"result\":{\"tools\":[{\"name\":\"mcp_search\",\"description\":\"Search MCP\"}]}}";
        List<CustomTool> tools = McpToolGateway.parseToolsResponse(response);
        assertEquals(1, tools.size());
        assertEquals("mcp_search", tools.get(0).name);
    }
}
