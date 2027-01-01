package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class EditorSnippetsTest {
    @Test public void expandsPlaceholdersAndOrdersTabStopsNumerically() {
        EditorSnippets.Insertion insertion = EditorSnippets.insert("", 0, 0,
                "call(${2:second}, ${1:first})");

        assertEquals("call(second, first)", insertion.text);
        assertEquals(13, insertion.stops.get(0).start);
        assertEquals(18, insertion.stops.get(0).end);
        assertEquals(5, insertion.stops.get(1).start);
        assertEquals(11, insertion.stops.get(1).end);
        assertEquals(13, insertion.cursor);
    }

    @Test public void replacesSelectionAndShiftsStopsIntoDocument() {
        EditorSnippets.Insertion insertion = EditorSnippets.insert("before old after", 7, 10,
                "if (${1:condition})");

        assertEquals("before if (condition) after", insertion.text);
        assertEquals(11, insertion.stops.get(0).start);
        assertEquals(20, insertion.stops.get(0).end);
        assertEquals(11, insertion.cursor);
    }

    @Test public void handlesEmptyPlaceholderAndClampedSelection() {
        EditorSnippets.Insertion insertion = EditorSnippets.insert("abc", -1, 99, "${1}");

        assertEquals("", insertion.text);
        assertEquals(0, insertion.stops.get(0).start);
        assertEquals(0, insertion.stops.get(0).end);
        assertEquals(0, insertion.cursor);
    }

    @Test public void substitutesFileVariablesAndLoadsLanguageAndWorkspaceSnippets() throws Exception {
        java.nio.file.Path tmp = java.nio.file.Files.createTempDirectory("snip-ws");
        try {
            java.nio.file.Path cfgDir = tmp.resolve(".fullaicontr");
            java.nio.file.Files.createDirectories(cfgDir);
            java.nio.file.Files.write(cfgDir.resolve("snippets.json"),
                    "{\"custom\":{\"body\":[\"// $TM_FILENAME\",\"log(${1:msg})\"]}}".getBytes(java.nio.charset.StandardCharsets.UTF_8));

            java.util.List<EditorSnippets.SnippetEntry> kt = EditorSnippets.snippetsForFile(
                    tmp.toFile(), "src/Screen.kt", "    ");
            boolean hasWhen = false;
            boolean hasCustom = false;
            for (EditorSnippets.SnippetEntry e : kt) {
                if ("when".equals(e.name)) hasWhen = true;
                if ("★ custom".equals(e.name)) hasCustom = true;
            }
            assertEquals(true, hasWhen);
            assertEquals(true, hasCustom);

            EditorSnippets.Insertion ins = EditorSnippets.insert(
                    "", 0, 0, "// $TM_FILENAME:$TM_FILENAME_BASE(${1:arg})", "src/Screen.kt");
            assertEquals("// Screen.kt:Screen(arg)", ins.text);
        } finally {
            java.nio.file.Files.deleteIfExists(tmp.resolve(".fullaicontr/snippets.json"));
            java.nio.file.Files.deleteIfExists(tmp.resolve(".fullaicontr"));
            java.nio.file.Files.deleteIfExists(tmp);
        }
    }
}
