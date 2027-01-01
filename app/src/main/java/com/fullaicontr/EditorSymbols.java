package com.fullaicontr;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Multi-language line-based file symbol outline (k08-file-symbol-outline). */
final class EditorSymbols {
    private static final Pattern JAVA_TYPE = Pattern.compile(
            "^(?:(?:public|protected|private|abstract|final|static|sealed|non-sealed|strictfp)\\s+)*"
                    + "(class|interface|enum|record)\\s+([A-Za-z_$][\\w$]*).*");
    private static final Pattern JAVA_METHOD = Pattern.compile(
            "^(?:(?:public|protected|private|static|final|abstract|synchronized|native|default|strictfp)"
                    + "\\s+)*(?:[\\w$?.<>\\[\\],]+\\s+)+([A-Za-z_$][\\w$]*)\\s*"
                    + "\\([^;{}]*\\)\\s*(?:throws\\s+[\\w$., ]+)?\\s*\\{.*");

    private static final Pattern KT_TYPE = Pattern.compile(
            "^(?:(?:public|internal|private|protected|abstract|open|sealed|data|enum|annotation|value|inline|inner|companion)\\s+)*"
                    + "(class|interface|object|typealias)\\s+([A-Za-z_][\\w]*).*");
    private static final Pattern KT_FUN = Pattern.compile(
            "^(?:(?:public|internal|private|protected|override|open|suspend|inline|operator|infix|tailrec|external|actual|expect)\\s+)*"
                    + "fun\\s+(?:<[^>]+>\\s*)?(?:[A-Za-z_][\\w<>?.*]*\\.)?([A-Za-z_][\\w]*)\\s*\\(.*");
    private static final Pattern KT_PROP = Pattern.compile(
            "^(?:(?:public|internal|private|protected|override|open|const|lateinit)\\s+)*"
                    + "(val|var)\\s+([A-Za-z_][\\w]*)\\s*(?::|=).*");

    private static final Pattern PY_SYMBOL = Pattern.compile(
            "^(?:async\\s+)?(class|def)\\s+([A-Za-z_][\\w]*).*");

    private static final Pattern JS_TYPE = Pattern.compile(
            "^(?:export\\s+(?:default\\s+)?)?(?:abstract\\s+)?(class|interface|enum|type)\\s+([A-Za-z_$][\\w$]*).*");
    private static final Pattern JS_FUNC = Pattern.compile(
            "^(?:export\\s+(?:default\\s+)?)?(?:async\\s+)?function\\s*\\*?\\s*([A-Za-z_$][\\w$]*)\\s*\\(.*");
    private static final Pattern JS_ARROW = Pattern.compile(
            "^(?:export\\s+)?(?:const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*(?:async\\s+)?(?:\\([^)]*\\)|[A-Za-z_$][\\w$]*)\\s*=>.*");
    private static final Pattern JS_METHOD = Pattern.compile(
            "^(?:(?:public|private|protected|static|async|readonly|override|get|set)\\s+)*"
                    + "([A-Za-z_$][\\w$]*)\\s*\\([^;{}]*\\)\\s*(?::[^{;]+)?\\{.*");

    private static final Pattern MD_HEADING = Pattern.compile("^(#{1,6})\\s+(.+?)\\s*#*$");

    private static final Set<String> CONTROL_KEYWORDS = new HashSet<>(Arrays.asList(
            "if", "else", "for", "while", "switch", "catch", "try", "finally",
            "return", "throw", "new", "typeof", "delete", "super", "constructor"
    ));

    private EditorSymbols() { }

    static List<Symbol> find(String source) {
        return findForFile("Main.java", source);
    }

    static List<Symbol> findForFile(String fileName, String source) {
        String text = source == null ? "" : source;
        List<Symbol> symbols = new ArrayList<>();
        if (text.isEmpty()) return symbols;

        String ext = extension(fileName);
        int line = 1;
        int start = 0;
        int braceDepth = 0;
        boolean inBlockComment = false;

        while (start <= text.length()) {
            int end = text.indexOf('\n', start);
            if (end < 0) end = text.length();
            String rawLine = text.substring(start, end);
            String trimmed = rawLine.trim();

            if ("md".equals(ext) || "markdown".equals(ext)) {
                Matcher md = MD_HEADING.matcher(trimmed);
                if (md.matches()) {
                    int hashes = md.group(1).length();
                    symbols.add(new Symbol("h" + hashes, md.group(2), line, start, Math.max(0, hashes - 1)));
                }
            } else if ("py".equals(ext)) {
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    Matcher py = PY_SYMBOL.matcher(trimmed);
                    if (py.matches()) {
                        int depth = leadingSpaces(rawLine) / 4;
                        symbols.add(new Symbol(py.group(1), py.group(2), line, start, depth));
                    }
                }
            } else {
                String clean = stripLineComments(trimmed, inBlockComment);
                inBlockComment = updateBlockCommentState(trimmed, inBlockComment);
                if (!clean.isEmpty()) {
                    int depth = Math.max(0, braceDepth);
                    if ("kt".equals(ext) || "kts".equals(ext)) {
                        matchKotlin(clean, line, start, depth, symbols);
                    } else if ("js".equals(ext) || "jsx".equals(ext)
                            || "ts".equals(ext) || "tsx".equals(ext)
                            || "mjs".equals(ext) || "cjs".equals(ext)) {
                        matchJsTs(clean, line, start, depth, symbols);
                    } else {
                        matchJava(clean, line, start, depth, symbols);
                    }
                    braceDepth = Math.max(0, braceDepth + netBraceDelta(clean));
                }
            }

            if (end == text.length()) break;
            start = end + 1;
            line++;
        }
        return symbols;
    }

    private static void matchJava(String declaration, int line, int start, int depth, List<Symbol> out) {
        Matcher type = JAVA_TYPE.matcher(declaration);
        if (type.matches()) {
            out.add(new Symbol(type.group(1), type.group(2), line, start, depth));
            return;
        }
        Matcher method = JAVA_METHOD.matcher(declaration);
        if (method.matches()) {
            out.add(new Symbol("method", method.group(1), line, start, depth));
        }
    }

    private static void matchKotlin(String declaration, int line, int start, int depth, List<Symbol> out) {
        Matcher type = KT_TYPE.matcher(declaration);
        if (type.matches()) {
            out.add(new Symbol(type.group(1), type.group(2), line, start, depth));
            return;
        }
        Matcher fun = KT_FUN.matcher(declaration);
        if (fun.matches()) {
            out.add(new Symbol("fun", fun.group(1), line, start, depth));
            return;
        }
        if (depth <= 1) {
            Matcher prop = KT_PROP.matcher(declaration);
            if (prop.matches()) {
                out.add(new Symbol(prop.group(1), prop.group(2), line, start, depth));
            }
        }
    }

    private static void matchJsTs(String declaration, int line, int start, int depth, List<Symbol> out) {
        Matcher type = JS_TYPE.matcher(declaration);
        if (type.matches()) {
            out.add(new Symbol(type.group(1), type.group(2), line, start, depth));
            return;
        }
        Matcher func = JS_FUNC.matcher(declaration);
        if (func.matches()) {
            out.add(new Symbol("function", func.group(1), line, start, depth));
            return;
        }
        if (depth == 0) {
            Matcher arrow = JS_ARROW.matcher(declaration);
            if (arrow.matches()) {
                out.add(new Symbol("fn", arrow.group(1), line, start, depth));
                return;
            }
        }
        if (depth >= 1) {
            Matcher method = JS_METHOD.matcher(declaration);
            if (method.matches()) {
                String name = method.group(1);
                String kind = "constructor".equals(name) ? "constructor" : "method";
                if (!CONTROL_KEYWORDS.contains(name) || "constructor".equals(name)) {
                    out.add(new Symbol(kind, name, line, start, depth));
                }
            }
        }
    }

    private static String extension(String fileName) {
        if (fileName == null) return "";
        int slash = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
        String base = slash >= 0 ? fileName.substring(slash + 1) : fileName;
        int dot = base.lastIndexOf('.');
        if (dot < 0 || dot == base.length() - 1) return "";
        return base.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static int leadingSpaces(String rawLine) {
        int count = 0;
        for (int i = 0; i < rawLine.length(); i++) {
            char c = rawLine.charAt(i);
            if (c == ' ') count++;
            else if (c == '\t') count += 4;
            else break;
        }
        return count;
    }

    private static String stripLineComments(String trimmed, boolean startedInBlockComment) {
        if (startedInBlockComment) {
            int close = trimmed.indexOf("*/");
            if (close < 0) return "";
            trimmed = trimmed.substring(close + 2).trim();
        }
        if (trimmed.startsWith("//")) return "";
        if (trimmed.startsWith("/*")) {
            int close = trimmed.indexOf("*/");
            if (close < 0) return "";
            trimmed = trimmed.substring(close + 2).trim();
        }
        return trimmed;
    }

    private static boolean updateBlockCommentState(String trimmed, boolean inBlock) {
        boolean state = inBlock;
        int idx = 0;
        while (idx < trimmed.length()) {
            if (state) {
                int close = trimmed.indexOf("*/", idx);
                if (close < 0) return true;
                state = false;
                idx = close + 2;
            } else {
                int lineComment = trimmed.indexOf("//", idx);
                int open = trimmed.indexOf("/*", idx);
                if (open < 0 || (lineComment >= 0 && lineComment < open)) return false;
                state = true;
                idx = open + 2;
            }
        }
        return state;
    }

    private static int netBraceDelta(String line) {
        int delta = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\') {
                i++;
                continue;
            }
            if (!inDouble && c == '\'') {
                inSingle = !inSingle;
            } else if (!inSingle && c == '"') {
                inDouble = !inDouble;
            } else if (!inSingle && !inDouble) {
                if (c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') break;
                if (c == '{') delta++;
                else if (c == '}') delta--;
            }
        }
        return delta;
    }

    static final class Symbol {
        final String kind;
        final String name;
        final int line;
        final int offset;
        final int depth;

        Symbol(String kind, String name, int line, int offset) {
            this(kind, name, line, offset, 0);
        }

        Symbol(String kind, String name, int line, int offset, int depth) {
            this.kind = kind;
            this.name = name;
            this.line = line;
            this.offset = offset;
            this.depth = Math.max(0, depth);
        }

        String label() {
            StringBuilder sb = new StringBuilder();
            int indent = Math.min(depth, 4);
            for (int i = 0; i < indent; i++) sb.append("  ");
            return sb.append("Zeile ").append(line).append(" · ").append(kind).append(' ').append(name).toString();
        }
    }
}
