package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class EditorMultiEditTest {
    @Test public void replacesAllLiteralNonOverlappingMatches() {
        EditorMultiEdit.Result result = EditorMultiEdit.replaceAll("cat catapult cat", "cat", "dog");
        assertEquals("dog dogapult dog", result.text);
        assertEquals(3, result.replacements);
        assertEquals(3, result.cursor);
    }

    @Test public void emptyTargetDoesNotModifyText() {
        EditorMultiEdit.Result result = EditorMultiEdit.replaceAll("unchanged", "", "x");
        assertEquals("unchanged", result.text);
        assertEquals(0, result.replacements);
        assertEquals(0, EditorMultiEdit.countOccurrences("text", ""));
    }

    @Test public void selectsNextOccurrencesAndAppliesBatchMultiCursorAndLineEdits() {
        String code = "int count = 1;\ncount++;\nreturn count;\n";
        java.util.List<EditorMultiEdit.Span> spans = new java.util.ArrayList<>();
        EditorMultiEdit.MultiSelection first = EditorMultiEdit.selectNextOccurrence(code, spans, code.indexOf("count"));
        assertEquals("count", first.target);
        assertEquals(1, first.spans.size());

        EditorMultiEdit.MultiSelection second = EditorMultiEdit.selectNextOccurrence(code, first.spans, 0);
        assertEquals(2, second.spans.size());

        EditorMultiEdit.Result edited = EditorMultiEdit.applyToSpans(code, second.spans, "total");
        assertEquals(2, edited.replacements);
        assertEquals("int total = 1;\ntotal++;\nreturn count;\n", edited.text);

        EditorMultiEdit.Result commented = EditorMultiEdit.insertPrefixSuffixOnLines(
                "a\nb\nc\n", 1, 2, "// ", ";");
        assertEquals(2, commented.replacements);
        assertEquals("// a;\n// b;\nc\n", commented.text);
    }
}
