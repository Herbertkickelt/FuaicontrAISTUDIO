package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class EditorFoldingTest {
    @Test public void findsInnermostMultilineBlockAndCollapsesItsBody() {
        String text = "class A {\n  void f() {\n    run();\n  }\n}\n";
        int cursor = text.indexOf("run");
        EditorFolding.FoldRange range = EditorFolding.findRange(text, cursor);
        assertTrue(range != null);
        assertEquals(text.indexOf('{', text.indexOf("void")), range.open);
        assertEquals(text.indexOf('}', text.indexOf("run")), range.close);
        assertEquals("class A {\n  void f() { … 2 Zeilen gefaltet … }\n}\n",
                EditorFolding.collapse(text, range));
    }

    @Test public void ignoresBracesInsideStringsAndComments() {
        String text = "void f() {\n  String s = \"}\"; // {\n  run();\n}\n";
        EditorFolding.FoldRange range = EditorFolding.findRange(text, text.indexOf("run"));
        assertTrue(range != null);
        assertEquals(text.lastIndexOf('}'), range.close);
    }

    @Test public void doesNotFoldSingleLineOrUnmatchedBlocks() {
        assertNull(EditorFolding.findRange("call();", 0));
        assertNull(EditorFolding.findRange("void f() {\n  run();", 12));
    }

    @Test public void findsMatchingParenthesesBracketsAndBracesOutsideStringsAndComments() {
        String text = "String s = \"()\"; // []\ncall(items[0]); { nested(); }";
        int callOpen = text.indexOf('(', text.indexOf("call"));
        int callClose = text.indexOf(')', callOpen);
        int arrayOpen = text.indexOf('[', callOpen);
        int arrayClose = text.indexOf(']', arrayOpen);
        int braceOpen = text.indexOf('{', text.indexOf("call"));
        int braceClose = text.indexOf('}', braceOpen);
        int commentBracket = text.indexOf('[', text.indexOf("//"));
        int stringParen = text.indexOf('(', text.indexOf('"'));
        assertEquals(callClose, EditorFolding.findMatchingBracket(text, callOpen));
        assertEquals(callOpen, EditorFolding.findMatchingBracket(text, callClose + 1));
        assertEquals(arrayClose, EditorFolding.findMatchingBracket(text, arrayOpen));
        assertEquals(braceClose, EditorFolding.findMatchingBracket(text, braceOpen));
        assertEquals(-1, EditorFolding.findMatchingBracket(text, commentBracket));
        assertEquals(-1, EditorFolding.findMatchingBracket(text, stringParen));
    }

    @Test public void findsTopLevelAndImportRangesAndCollapsesMultipleNonOverlappingBlocks() {
        String code = "import a.One;\nimport b.Two;\nclass A {\n  void x() {\n  }\n}\nclass B {\n  void y() {\n  }\n}\n";
        EditorFolding.FoldRange imp = EditorFolding.findImportRange(code);
        assertTrue(imp != null);
        assertEquals(1, imp.hiddenLines);

        java.util.List<EditorFolding.FoldRange> top = EditorFolding.findTopLevelRanges(code);
        assertEquals(2, top.size());
        java.util.List<EditorFolding.FoldRange> all = new java.util.ArrayList<>(top);
        all.add(imp);
        String collapsed = EditorFolding.collapseAll(code, all);
        assertTrue(collapsed.contains("Import-Zeilen gefaltet"));
        assertTrue(collapsed.contains("class A { … 3 Zeilen gefaltet … }"));
        assertTrue(collapsed.contains("class B { … 3 Zeilen gefaltet … }"));
    }
}
