package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class EditorQuickFixesTest {
    @Test public void removesOnlyCurrentLineTrailingSpacesAndTabs() {
        EditorQuickFixes.Fix fix = EditorQuickFixes.removeTrailingWhitespace(
                "first  \nsecond\t \nthird", 12);

        assertEquals("first  \nsecond\nthird", fix.text);
        assertEquals(12, fix.cursor);
    }

    @Test public void clampsCursorWhenItWasInsideRemovedWhitespace() {
        EditorQuickFixes.Fix fix = EditorQuickFixes.removeTrailingWhitespace("line   \nnext", 6);

        assertEquals("line\nnext", fix.text);
        assertEquals(4, fix.cursor);
    }

    @Test public void reportsNoFixWhenCurrentLineHasNoTrailingWhitespace() {
        assertNull(EditorQuickFixes.removeTrailingWhitespace("line  \nnext", 9));
    }

    @Test public void convertsLeadingTabsAddsMissingSemicolonAndCollapsesBlankLines() {
        EditorQuickFixes.Fix tabs = EditorQuickFixes.convertLeadingTabsToSpaces("\t\tx = 1;", 4, 4);
        assertEquals("        x = 1;", tabs.text);
        assertEquals(10, tabs.cursor);

        EditorQuickFixes.Fix semi = EditorQuickFixes.addMissingSemicolon("int x = 5", 9, "Main.java");
        assertEquals("int x = 5;", semi.text);
        assertEquals(10, semi.cursor);

        assertNull(EditorQuickFixes.addMissingSemicolon("if (ok)", 7, "Main.java"));
        assertNull(EditorQuickFixes.addMissingSemicolon("x = 5", 5, "script.py"));

        EditorQuickFixes.Fix blank = EditorQuickFixes.collapseExtraBlankLines("a\n\n\n\nb", 5);
        assertEquals("a\n\nb", blank.text);
    }

    @Test public void suggestFixesAggregatesApplicableLineFixes() {
        java.util.List<EditorQuickFixes.NamedFix> fixes = EditorQuickFixes.suggestFixes(
                "\treturn call()  \n\n\n", 14, "Main.java", 4);
        assertEquals(4, fixes.size());
    }
}