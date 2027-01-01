package com.fullaicontr;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Small, deterministic editor quick-fixes that never infer or rewrite semantic meaning (k07). */
final class EditorQuickFixes {
    private EditorQuickFixes() { }

    static final class Fix {
        final String text;
        final int cursor;

        Fix(String text, int cursor) {
            this.text = text;
            this.cursor = cursor;
        }
    }

    static final class NamedFix {
        final String title;
        final String description;
        final Fix fix;

        NamedFix(String title, String description, Fix fix) {
            this.title = title;
            this.description = description;
            this.fix = fix;
        }
    }

    static List<NamedFix> suggestFixes(String source, int cursor, String fileName, int indentSize) {
        List<NamedFix> list = new ArrayList<>();
        Fix trailing = removeTrailingWhitespace(source, cursor);
        if (trailing != null) {
            list.add(new NamedFix("Nachgestellte Leerzeichen entfernen",
                    "Entfernt Leerzeichen und Tabs am Ende der aktuellen Zeile.", trailing));
        }
        Fix leadingTabs = convertLeadingTabsToSpaces(source, cursor, indentSize);
        if (leadingTabs != null) {
            list.add(new NamedFix("Führende Tabs in Leerzeichen umwandeln",
                    "Ersetzt Tabs am Zeilenanfang durch " + Math.max(1, indentSize) + " Leerzeichen.", leadingTabs));
        }
        Fix semicolon = addMissingSemicolon(source, cursor, fileName);
        if (semicolon != null) {
            list.add(new NamedFix("Fehlenden Strichpunkt ergänzen",
                    "Fügt ';' am Ende der aktuellen Anweisungszeile ein.", semicolon));
        }
        Fix blankLines = collapseExtraBlankLines(source, cursor);
        if (blankLines != null) {
            list.add(new NamedFix("Mehrfache Leerzeilen zusammenfassen",
                    "Reduziert aufeinanderfolgende Leerzeilen auf eine einzige Leerzeile.", blankLines));
        }
        return list;
    }

    static Fix removeTrailingWhitespace(String source, int cursor) {
        String text = textSafe(source);
        int position = Math.max(0, Math.min(cursor, text.length()));
        int lineStart = text.lastIndexOf('\n', Math.max(0, position - 1)) + 1;
        int lineEnd = text.indexOf('\n', position);
        if (lineEnd < 0) lineEnd = text.length();
        int contentEnd = lineEnd;
        while (contentEnd > lineStart
                && (text.charAt(contentEnd - 1) == ' ' || text.charAt(contentEnd - 1) == '\t')) {
            contentEnd--;
        }
        if (contentEnd == lineEnd) return null;
        String fixed = text.substring(0, contentEnd) + text.substring(lineEnd);
        int fixedCursor = Math.min(position, contentEnd);
        return new Fix(fixed, fixedCursor);
    }

    static Fix convertLeadingTabsToSpaces(String source, int cursor, int indentSize) {
        String text = textSafe(source);
        int position = Math.max(0, Math.min(cursor, text.length()));
        int lineStart = text.lastIndexOf('\n', Math.max(0, position - 1)) + 1;
        int lineEnd = text.indexOf('\n', position);
        if (lineEnd < 0) lineEnd = text.length();
        int tabCount = 0;
        while (lineStart + tabCount < lineEnd && text.charAt(lineStart + tabCount) == '\t') {
            tabCount++;
        }
        if (tabCount == 0) return null;
        int width = Math.max(1, Math.min(indentSize, 8));
        StringBuilder spaces = new StringBuilder(tabCount * width);
        for (int i = 0; i < tabCount * width; i++) spaces.append(' ');
        String fixed = text.substring(0, lineStart) + spaces + text.substring(lineStart + tabCount);
        int newCursor = position <= lineStart + tabCount
                ? lineStart + Math.min(position - lineStart, tabCount) * width
                : position + tabCount * (width - 1);
        return new Fix(fixed, Math.max(0, Math.min(newCursor, fixed.length())));
    }

    static Fix addMissingSemicolon(String source, int cursor, String fileName) {
        if (fileName == null) return null;
        String low = fileName.toLowerCase(Locale.ROOT);
        if (!(low.endsWith(".java") || low.endsWith(".js") || low.endsWith(".ts"))) return null;
        String text = textSafe(source);
        int position = Math.max(0, Math.min(cursor, text.length()));
        int lineStart = text.lastIndexOf('\n', Math.max(0, position - 1)) + 1;
        int lineEnd = text.indexOf('\n', position);
        if (lineEnd < 0) lineEnd = text.length();
        String line = text.substring(lineStart, lineEnd);
        String trimmed = line.trim();
        if (trimmed.isEmpty()) return null;
        if (trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")
                || trimmed.startsWith("@")) return null;
        char last = trimmed.charAt(trimmed.length() - 1);
        if (last == ';' || last == '{' || last == '}' || last == ':' || last == ',' || last == ')') {
            if (last == ')' && (trimmed.startsWith("if") || trimmed.startsWith("for")
                    || trimmed.startsWith("while") || trimmed.startsWith("switch")
                    || trimmed.startsWith("catch"))) {
                return null;
            }
            if (last != ')') return null;
        }
        int wsEnd = lineEnd;
        while (wsEnd > lineStart && (text.charAt(wsEnd - 1) == ' ' || text.charAt(wsEnd - 1) == '\t')) {
            wsEnd--;
        }
        String fixed = text.substring(0, wsEnd) + ";" + text.substring(wsEnd);
        int fixedCursor = position >= wsEnd ? position + 1 : position;
        return new Fix(fixed, fixedCursor);
    }

    static Fix collapseExtraBlankLines(String source, int cursor) {
        String text = textSafe(source);
        int position = Math.max(0, Math.min(cursor, text.length()));
        if (!text.contains("\n\n\n")) return null;
        String fixed = text.replaceAll("\\n{3,}", "\n\n");
        if (fixed.equals(text)) return null;
        int fixedCursor = Math.min(position, fixed.length());
        return new Fix(fixed, fixedCursor);
    }

    private static String textSafe(String s) {
        return s == null ? "" : s;
    }
}
