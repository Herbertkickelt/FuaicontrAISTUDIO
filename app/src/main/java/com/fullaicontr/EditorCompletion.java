package com.fullaicontr;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Bounded identifier, workspace-symbol, and language-keyword completion (k04-completion). */
final class EditorCompletion {
    private static final int MAX_SOURCE_CHARS = 1_000_000;

    private static final List<String> JAVA_KEYWORDS = Arrays.asList(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
            "continue", "default", "do", "double", "else", "enum", "extends", "false", "final",
            "finally", "float", "for", "if", "implements", "import", "instanceof", "int",
            "interface", "long", "native", "new", "null", "package", "private", "protected",
            "public", "return", "short", "static", "super", "switch", "synchronized", "this",
            "throw", "throws", "transient", "true", "try", "void", "volatile", "while"
    );

    private static final List<String> KOTLIN_KEYWORDS = Arrays.asList(
            "abstract", "annotation", "as", "break", "by", "catch", "class", "companion",
            "const", "constructor", "continue", "data", "do", "else", "enum", "false", "final",
            "finally", "for", "fun", "if", "import", "in", "init", "inner", "interface",
            "internal", "is", "lateinit", "null", "object", "open", "operator", "out",
            "override", "package", "private", "protected", "public", "return", "sealed",
            "super", "suspend", "this", "throw", "true", "try", "typealias", "val", "var",
            "when", "while"
    );

    private static final List<String> PYTHON_KEYWORDS = Arrays.asList(
            "and", "as", "assert", "async", "await", "break", "class", "continue", "def",
            "del", "elif", "else", "except", "False", "finally", "for", "from", "global",
            "if", "import", "in", "is", "lambda", "None", "nonlocal", "not", "or", "pass",
            "raise", "return", "True", "try", "while", "with", "yield"
    );

    private static final List<String> JS_TS_KEYWORDS = Arrays.asList(
            "async", "await", "boolean", "break", "case", "catch", "class", "const",
            "continue", "default", "delete", "do", "else", "enum", "export", "extends",
            "false", "finally", "for", "function", "if", "implements", "import", "in",
            "instanceof", "interface", "let", "new", "null", "number", "private",
            "protected", "public", "readonly", "return", "static", "string", "super",
            "switch", "this", "throw", "true", "try", "type", "typeof", "undefined", "var",
            "void", "while"
    );

    private EditorCompletion() { }

    static final class Result {
        final String text;
        final int cursor;

        Result(String text, int cursor) {
            this.text = text;
            this.cursor = cursor;
        }
    }

    static List<String> suggestions(List<String> sources, String text, int cursor, int maxResults) {
        String current = text == null ? "" : text;
        int position = Math.max(0, Math.min(cursor, current.length()));
        int prefixStart = findPrefixStart(current, position);
        if (prefixStart < 0) return Collections.emptyList();
        String prefix = current.substring(prefixStart, position);
        Set<String> matches = new HashSet<>();
        int remaining = MAX_SOURCE_CHARS;
        if (sources != null) {
            for (String source : sources) {
                if (source == null || remaining <= 0) continue;
                int length = Math.min(source.length(), remaining);
                collect(source, length, prefix, false, matches);
                remaining -= length;
            }
        }
        matches.remove(prefix);
        List<String> result = new ArrayList<>(matches);
        result.sort(Comparator.comparing((String word) -> word.toLowerCase(Locale.ROOT))
                .thenComparing(Comparator.naturalOrder()));
        int limit = Math.max(0, Math.min(maxResults, 100));
        if (result.size() > limit) return new ArrayList<>(result.subList(0, limit));
        return result;
    }

    static List<String> suggestionsForFile(String fileName, List<String> sources,
                                           List<String> workspaceSymbols,
                                           String text, int cursor, int maxResults) {
        String current = text == null ? "" : text;
        int position = Math.max(0, Math.min(cursor, current.length()));
        int prefixStart = findPrefixStart(current, position);
        if (prefixStart < 0) return Collections.emptyList();
        String prefix = current.substring(prefixStart, position);
        boolean memberContext = prefixStart > 0 && current.charAt(prefixStart - 1) == '.';

        Set<String> matches = new HashSet<>();
        int remaining = MAX_SOURCE_CHARS;
        if (sources != null) {
            for (String source : sources) {
                if (source == null || remaining <= 0) continue;
                int length = Math.min(source.length(), remaining);
                collect(source, length, prefix, true, matches);
                remaining -= length;
            }
        }
        if (workspaceSymbols != null) {
            for (String sym : workspaceSymbols) {
                if (sym == null) continue;
                String trimmed = sym.trim();
                if (trimmed.length() > prefix.length()
                        && trimmed.regionMatches(true, 0, prefix, 0, prefix.length())) {
                    matches.add(trimmed);
                }
            }
        }
        if (!memberContext) {
            for (String kw : keywordsForFile(fileName)) {
                if (kw.length() > prefix.length()
                        && kw.regionMatches(true, 0, prefix, 0, prefix.length())) {
                    matches.add(kw);
                }
            }
        }

        matches.remove(prefix);
        List<String> result = new ArrayList<>(matches);
        result.sort((a, b) -> {
            boolean aExact = a.startsWith(prefix);
            boolean bExact = b.startsWith(prefix);
            if (aExact != bExact) return aExact ? -1 : 1;
            int cmp = a.toLowerCase(Locale.ROOT).compareTo(b.toLowerCase(Locale.ROOT));
            return cmp != 0 ? cmp : a.compareTo(b);
        });
        int limit = Math.max(0, Math.min(maxResults, 100));
        if (result.size() > limit) return new ArrayList<>(result.subList(0, limit));
        return result;
    }

    static List<String> keywordsForFile(String fileName) {
        if (fileName == null) return Collections.emptyList();
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".java")) return JAVA_KEYWORDS;
        if (lower.endsWith(".kt") || lower.endsWith(".kts")) return KOTLIN_KEYWORDS;
        if (lower.endsWith(".py")) return PYTHON_KEYWORDS;
        if (lower.endsWith(".js") || lower.endsWith(".jsx")
                || lower.endsWith(".ts") || lower.endsWith(".tsx")) return JS_TS_KEYWORDS;
        return Collections.emptyList();
    }

    static Result complete(String text, int cursor, String replacement) {
        String source = text == null ? "" : text;
        String value = replacement == null ? "" : replacement;
        int position = Math.max(0, Math.min(cursor, source.length()));
        int start = findPrefixStart(source, position);
        if (start < 0) return new Result(source, position);
        String result = source.substring(0, start) + value + source.substring(position);
        return new Result(result, start + value.length());
    }

    private static int findPrefixStart(String current, int position) {
        int prefixStart = position;
        while (prefixStart > 0 && Character.isJavaIdentifierPart(current.charAt(prefixStart - 1))) {
            prefixStart--;
        }
        if (prefixStart == position || !Character.isJavaIdentifierStart(current.charAt(prefixStart))) {
            return -1;
        }
        return prefixStart;
    }

    private static void collect(String source, int length, String prefix,
                                boolean ignoreCase, Set<String> matches) {
        int i = 0;
        while (i < length) {
            if (!Character.isJavaIdentifierStart(source.charAt(i))) { i++; continue; }
            int start = i++;
            while (i < length && Character.isJavaIdentifierPart(source.charAt(i))) i++;
            if (i - start > prefix.length()
                    && source.regionMatches(ignoreCase, start, prefix, 0, prefix.length())) {
                matches.add(source.substring(start, i));
            }
        }
    }
}
