package com.fullaicontr;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LanguageServerClientTest {
    @Test
    public void buildsLspRequestsAndParsesDiagnostics() {
        String init = LanguageServerClient.buildInitializeRequest(1L, "file:///workspace");
        assertTrue(init.contains("\"method\":\"initialize\""));
        assertTrue(init.contains("file:///workspace"));

        String open = LanguageServerClient.buildDidOpenRequest("file:///workspace/Main.java", "java", "class Main {}");
        assertTrue(open.contains("textDocument/didOpen"));

        String notif = "{\"jsonrpc\":\"2.0\",\"method\":\"textDocument/publishDiagnostics\",\"params\":{\"uri\":\"file:///Main.java\",\"diagnostics\":[{\"range\":{\"start\":{\"line\":5,\"character\":2}},\"message\":\"Unused variable\"}]}}";
        List<LanguageServerClient.Diagnostic> diags = LanguageServerClient.parsePublishDiagnostics(notif);
        assertEquals(1, diags.size());
        assertEquals(6, diags.get(0).line);
        assertEquals("Unused variable", diags.get(0).message);
    }
}
