package com.fullaicontr;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EditorCompletionTest {
    @Test public void suggestsDistinctPrefixMatchesAcrossOpenBuffers() {
        List<String> matches = EditorCompletion.suggestions(
                Arrays.asList("class Main { printValue(); private String primary; }",
                        "printValue(); private String project;"),
                "pri", 3, 10);
        assertEquals(Arrays.asList("primary", "printValue", "private"), matches);
    }

    @Test public void replacesOnlyTheIdentifierPrefixBeforeCursor() {
        EditorCompletion.Result result = EditorCompletion.complete("priValue();", 3, "print");
        assertEquals("printValue();", result.text);
        assertEquals(5, result.cursor);
    }

    @Test public void emptyPrefixAndNoMatchesReturnNoSuggestions() {
        assertTrue(EditorCompletion.suggestions(Arrays.asList("alpha beta"), "", 0, 10).isEmpty());
        assertTrue(EditorCompletion.suggestions(Arrays.asList("alpha beta"), "zzz", 3, 10).isEmpty());
    }

    @Test public void resultCountIsBounded() {
        assertEquals(1, EditorCompletion.suggestions(Arrays.asList("alpha alpine algebra"),
                "al", 2, 1).size());
    }

    @Test public void suggestsLanguageKeywordsAndWorkspaceSymbolsOutsideMemberContext() {
        List<String> javaMatches = EditorCompletion.suggestionsForFile(
                "Main.java",
                Arrays.asList("class Main {}"),
                Arrays.asList("interfaceMethod", "internalHelper"),
                "int", 3, 20);
        assertTrue(javaMatches.contains("interface"));
        assertTrue(javaMatches.contains("interfaceMethod"));
        assertTrue(javaMatches.contains("internalHelper"));

        List<String> kotlinMatches = EditorCompletion.suggestionsForFile(
                "App.kt",
                Arrays.asList("fun run() {}"),
                Arrays.asList("suspendRunner"),
                "sus", 3, 20);
        assertTrue(kotlinMatches.contains("suspend"));
        assertTrue(kotlinMatches.contains("suspendRunner"));
    }

    @Test public void suppressesLanguageKeywordsInDotMemberContextAndPrioritizesExactCase() {
        List<String> memberMatches = EditorCompletion.suggestionsForFile(
                "Main.java",
                Arrays.asList("obj.returnValue(); obj.RetryHandler();"),
                Arrays.asList("resetState"),
                "obj.ret", 7, 20);
        assertTrue(memberMatches.contains("returnValue"));
        assertTrue(memberMatches.contains("RetryHandler"));
        assertTrue("Keywords like 'return' must not appear after '.'", !memberMatches.contains("return"));
        assertEquals("Exact case 'returnValue' ranks ahead of 'RetryHandler'",
                "returnValue", memberMatches.get(0));
    }
}