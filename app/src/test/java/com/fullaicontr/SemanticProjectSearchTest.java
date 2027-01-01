package com.fullaicontr;

import org.junit.Test;
import java.io.File;
import java.util.List;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SemanticProjectSearchTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void findsRelevantSnippetsAndScoresSymbolMatches() throws Exception {
        Workspace ws = new Workspace(tmp.getRoot());
        ws.writeFile(ws.resolve("src/Auth.java"), "public class AuthManager {\n    public void authenticateUser() {}\n}\n");
        ws.writeFile(ws.resolve("src/Main.java"), "class Main {\n    // authenticate here\n}\n");

        List<SemanticProjectSearch.SearchHit> hits = SemanticProjectSearch.search(ws, "authenticateUser", 10);
        assertTrue(hits.size() >= 1);
        assertEquals("src/Auth.java", hits.get(0).path);
        assertEquals(2, hits.get(0).line);
        assertTrue(hits.get(0).score > 10.0);
    }
}
