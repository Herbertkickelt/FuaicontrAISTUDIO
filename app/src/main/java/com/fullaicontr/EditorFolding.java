package com.fullaicontr;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Heuristic brace-based folding for source text; ignores braces in common comments and strings. */
final class EditorFolding {
    private EditorFolding() { }

    static final class FoldRange {
        final int open;
        final int close;
        final int hiddenLines;
        FoldRange(int open, int close, int hiddenLines) {
            this.open = open;
            this.close = close;
            this.hiddenLines = hiddenLines;
        }
    }

    static FoldRange findRange(String text, int cursor) {
        if (text == null || text.isEmpty()) return null;
        List<FoldRange> ranges = ranges(text);
        FoldRange best = null;
        int position = Math.max(0, Math.min(cursor, text.length()));
        for (FoldRange range : ranges) {
            boolean containsCursor = position >= range.open && position <= range.close;
            boolean sameLineAhead = position < range.open
                    && lineStart(text, position) == lineStart(text, range.open);
            if ((containsCursor || sameLineAhead)
                    && (best == null || range.close - range.open < best.close - best.open))
                best = range;
        }
        return best;
    }

    static int findMatchingBracket(String text, int cursor) {
        if (text == null || text.isEmpty()) return -1;
        int position = Math.max(0, Math.min(cursor, text.length()));
        int candidate = position < text.length() && isBracket(text.charAt(position))
                ? position
                : position > 0 && isBracket(text.charAt(position - 1)) ? position - 1 : -1;
        if (candidate < 0) return -1;
        for (BracketPair pair : bracketPairs(text)) {
            if (pair.open == candidate) return pair.close;
            if (pair.close == candidate) return pair.open;
        }
        return -1;
    }

    static String collapse(String text, FoldRange range) {
        if (text == null || range == null || range.open < 0 || range.close >= text.length()
                || range.open >= range.close || text.charAt(range.open) != '{'
                || text.charAt(range.close) != '}') return text;
        return text.substring(0, range.open + 1) + " … " + range.hiddenLines
                + " Zeilen gefaltet … " + text.substring(range.close);
    }

    private static List<FoldRange> ranges(String text) {
        List<FoldRange> result = new ArrayList<>();
        for (BracketPair pair : bracketPairs(text)) {
            if (text.charAt(pair.open) == '{') {
                int hiddenLines = countNewlines(text, pair.open + 1, pair.close);
                if (hiddenLines > 0) result.add(new FoldRange(pair.open, pair.close, hiddenLines));
            }
        }
        return result;
    }

    private static List<BracketPair> bracketPairs(String text) {
        List<BracketPair> result = new ArrayList<>();
        Deque<Integer> opens = new ArrayDeque<>();
        int state = 0;
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';
            if (state == 1) {
                if (c == '\n') state = 0;
                continue;
            }
            if (state == 2) {
                if (c == '*' && next == '/') { state = 0; i++; }
                continue;
            }
            if (state == 3 || state == 4 || state == 5) {
                if (escaped) escaped = false;
                else if (c == '\\') escaped = true;
                else if ((state == 3 && c == '"') || (state == 4 && c == '\'')
                        || (state == 5 && c == '`')) state = 0;
                continue;
            }
            if (c == '/' && next == '/') { state = 1; i++; continue; }
            if (c == '/' && next == '*') { state = 2; i++; continue; }
            if (c == '"') { state = 3; continue; }
            if (c == '\'') { state = 4; continue; }
            if (c == '`') { state = 5; continue; }
            if (isOpeningBracket(c)) opens.push(i);
            else if (isClosingBracket(c) && !opens.isEmpty()) {
                int open = opens.peek();
                if (matches(text.charAt(open), c)) {
                    opens.pop();
                    result.add(new BracketPair(open, i));
                }
            }
        }
        return result;
    }

    private static boolean isBracket(char c) {
        return isOpeningBracket(c) || isClosingBracket(c);
    }

    private static boolean isOpeningBracket(char c) {
        return c == '(' || c == '[' || c == '{';
    }

    private static boolean isClosingBracket(char c) {
        return c == ')' || c == ']' || c == '}';
    }

    private static boolean matches(char open, char close) {
        return open == '(' && close == ')' || open == '[' && close == ']'
                || open == '{' && close == '}';
    }

    private static final class BracketPair {
        final int open;
        final int close;
        BracketPair(int open, int close) {
            this.open = open;
            this.close = close;
        }
    }

    private static int lineStart(String text, int position) {
        int newline = text.lastIndexOf('\n', Math.max(0, position - 1));
        return newline + 1;
    }

    private static int countNewlines(String text, int start, int end) {
        int count = 0;
        for (int i = start; i < end; i++) if (text.charAt(i) == '\n') count++;
        return count;
    }

    static List<FoldRange> findTopLevelRanges(String text) {
        if (text == null || text.isEmpty()) return new ArrayList<>();
        List<FoldRange> all = ranges(text);
        List<FoldRange> top = new ArrayList<>();
        for (FoldRange r : all) {
            boolean inside = false;
            for (FoldRange other : all) {
                if (other != r && other.open < r.open && r.close < other.close) {
                    inside = true;
                    break;
                }
            }
            if (!inside) top.add(r);
        }
        java.util.Collections.sort(top, java.util.Comparator.comparingInt(r -> r.open));
        return top;
    }

    static FoldRange findImportRange(String text) {
        if (text == null || text.isEmpty()) return null;
        int start = 0;
        int firstImport = -1;
        int lastImportEnd = -1;
        int importLines = 0;
        while (start < text.length()) {
            int end = text.indexOf('\n', start);
            if (end < 0) end = text.length();
            String trimmed = text.substring(start, end).trim();
            if (trimmed.startsWith("import ")) {
                if (firstImport < 0) firstImport = start;
                lastImportEnd = end;
                importLines++;
            } else if (!trimmed.isEmpty() && firstImport >= 0) {
                break;
            }
            if (end == text.length()) break;
            start = end + 1;
        }
        if (importLines < 2 || firstImport < 0 || lastImportEnd <= firstImport) return null;
        return new FoldRange(firstImport, lastImportEnd, importLines - 1);
    }

    static String collapseAll(String text, List<FoldRange> foldList) {
        if (text == null || foldList == null || foldList.isEmpty()) return text == null ? "" : text;
        List<FoldRange> sorted = new ArrayList<>(foldList);
        java.util.Collections.sort(sorted, (a, b) -> Integer.compare(b.open, a.open));
        StringBuilder sb = new StringBuilder(text);
        int lastStart = Integer.MAX_VALUE;
        for (FoldRange r : sorted) {
            if (r == null || r.open < 0 || r.close > sb.length() || r.open >= r.close) continue;
            if (r.close >= lastStart) continue;
            if (r.close < sb.length() && sb.charAt(r.open) == '{' && sb.charAt(r.close) == '}') {
                sb.replace(r.open, r.close + 1, "{ … " + r.hiddenLines + " Zeilen gefaltet … }");
            } else {
                sb.replace(r.open, r.close, "// … " + (r.hiddenLines + 1) + " Import-Zeilen gefaltet …");
            }
            lastStart = r.open;
        }
        return sb.toString();
    }
}
