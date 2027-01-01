package com.fullaicontr;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RuntimeDebuggerClientTest {
    @Test
    public void buildsDapRequestsAndParsesStackFrames() {
        String init = RuntimeDebuggerClient.buildInitializeRequest(1L);
        assertTrue(init.contains("\"command\":\"initialize\""));

        String bp = RuntimeDebuggerClient.buildSetBreakpointsRequest(2L, "src/Main.java", 15);
        assertTrue(bp.contains("\"command\":\"setBreakpoints\""));
        assertTrue(bp.contains("src/Main.java"));

        String resp = "{\"seq\":3,\"type\":\"response\",\"command\":\"stackTrace\",\"body\":{\"stackFrames\":[{\"id\":1,\"name\":\"main\",\"source\":{\"path\":\"src/Main.java\"},\"line\":15}]}}";
        List<RuntimeDebuggerClient.StackFrame> frames = RuntimeDebuggerClient.parseStackTraceResponse(resp);
        assertEquals(1, frames.size());
        assertEquals("main", frames.get(0).name);
        assertEquals(15, frames.get(0).line);
        assertEquals("src/Main.java", frames.get(0).sourcePath);
    }
}
