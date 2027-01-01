package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EditorQuickInfoTest {
    @Test public void findsIdentifierAtOrImmediatelyBeforeCursor() {
        assertEquals("method", EditorQuickInfo.identifierAt("method()", 3));
        assertEquals("method", EditorQuickInfo.identifierAt("method()", 6));
        assertEquals("", EditorQuickInfo.identifierAt("()", 1));
    }

    @Test public void returnsLocalSignatureAndAdjacentJavadoc() {
        String source = "/** Run the task. */\npublic void runTask(int count) {\n}\n";
        String info = EditorQuickInfo.lookup(source, source.indexOf("runTask"), "");
        assertTrue(info.contains("Run the task."));
        assertTrue(info.contains("public void runTask(int count)"));
    }

    @Test public void doesNotReportDeclarationWhenSymbolIsNotLocallyDefined() {
        assertTrue(EditorQuickInfo.lookup("runTask();", 2, "")
                .contains("Keine lokale Deklaration gefunden"));
    }

    @Test public void resolvesHoverDocumentationAcrossWorkspaceFilesAndReturnsDefinitionLocation() throws Exception {
        java.io.File dir = java.nio.file.Files.createTempDirectory("qi-ws").toFile();
        Workspace ws = Workspace.openDirect(dir);
        ws.writeFile(ws.resolve("src/Helper.java"),
                "public class Helper {\n    /** Formats a greeting. */\n    public static String greetUser(String name) {\n        return name;\n    }\n}\n");
        String caller = "public class Main {\n    String out = Helper.greetUser(\"Ada\");\n}\n";
        EditorQuickInfo.LookupResult res = EditorQuickInfo.lookupInWorkspace(
                ws, "src/Main.java", caller, caller.indexOf("greetUser"), "");
        assertEquals("greetUser", res.symbol);
        assertEquals("src/Helper.java", res.targetPath);
        assertEquals(3, res.targetLine);
        assertTrue(res.message.contains("Formats a greeting."));
        assertTrue(res.message.contains("public static String greetUser"));
    }
}
