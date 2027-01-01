package com.fullaicontr;

import java.io.File;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local and workspace-wide hover documentation & definition lookup (k24-hover-documentation). */
final class EditorQuickInfo {
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_$][\\w$]*");
    private static final Pattern SIGNATURE = Pattern.compile(
            "(?m)^\\s*(?:(?:public|protected|private|internal|static|final|abstract|synchronized|native|default|override|suspend|async)"
                    + "\\s+)*(?:(?:fun|def|function)\\s+|[\\w$?.<>\\[\\],]+\\s+)+"
                    + "([A-Za-z_$][\\w$]*)\\s*\\([^;{}]*\\).*");

    static final class LookupResult {
        final String symbol;
        final String message;
        final String targetPath;
        final int targetLine;

        LookupResult(String symbol, String message, String targetPath, int targetLine) {
            this.symbol = symbol == null ? "" : symbol;
            this.message = message == null ? "" : message;
            this.targetPath = targetPath == null ? "" : targetPath;
            this.targetLine = targetLine;
        }

        boolean hasTargetLocation() {
            return !targetPath.isEmpty() && targetLine > 0;
        }
    }

    private EditorQuickInfo() { }

    static String identifierAt(String source, int cursor) {
        String text = source == null ? "" : source;
        int position = Math.max(0, Math.min(cursor, text.length()));
        int start = position;
        int end = position;
        if (start == text.length() || start >= 0 && start < text.length()
                && !Character.isJavaIdentifierPart(text.charAt(start))) start--;
        while (start >= 0 && Character.isJavaIdentifierPart(text.charAt(start))) start--;
        while (end < text.length() && Character.isJavaIdentifierPart(text.charAt(end))) end++;
        if (start + 1 >= end) return "";
        String identifier = text.substring(start + 1, end);
        Matcher matcher = IDENTIFIER.matcher(identifier);
        return matcher.matches() ? identifier : "";
    }

    static String lookup(String source, int cursor, String symbol) {
        String text = source == null ? "" : source;
        String name = symbol == null || symbol.isEmpty() ? identifierAt(text, cursor) : symbol;
        if (name.isEmpty()) return "";
        String[] lines = text.split("\\n", -1);
        int declarationLine = findDeclaration(lines, name);
        if (declarationLine >= 0) {
            return formatLineDoc(lines, declarationLine);
        }
        return "Symbol: " + name + "\nKeine lokale Deklaration gefunden.";
    }

    static LookupResult lookupInWorkspace(Workspace ws, String activePath, String activeSource, int cursor, String symbol) {
        String text = activeSource == null ? "" : activeSource;
        String name = (symbol == null || symbol.isEmpty()) ? identifierAt(text, cursor) : symbol;
        if (name.isEmpty()) return new LookupResult("", "", "", 0);

        String[] activeLines = text.split("\\n", -1);
        int localLine = findDeclaration(activeLines, name);
        if (localLine >= 0) {
            String doc = formatLineDoc(activeLines, localLine);
            return new LookupResult(name, doc, activePath == null ? "" : activePath, localLine + 1);
        }

        if (ws != null) {
            try {
                List<WorkspaceIdeTools.SymbolEntry> index =
                        WorkspaceIdeTools.buildSymbolIndex(ws, 400);

                for (WorkspaceIdeTools.SymbolEntry entry : index) {
                    if (name.equals(entry.name)) {
                        String docText = readDocFromFile(ws, entry);
                        String header = entry.path + ":" + entry.line
                                + " (" + entry.kind + ")\n\n";
                        return new LookupResult(
                                name, header + docText, entry.path, entry.line
                        );
                    }
                }
            } catch (java.io.IOException e) {
                return new LookupResult(
                        name,
                        "Symbolindex konnte nicht gelesen werden: " + e.getMessage(),
                        "",
                        0
                );
            }
        }
        return new LookupResult(name, "Symbol: " + name + "\nKeine Deklaration im Projekt gefunden.", "", 0);
    }

    private static String readDocFromFile(Workspace ws, WorkspaceIdeTools.SymbolEntry entry) {
        try {
            File f = ws.resolve(entry.path);
            String fileText = ws.readFile(f);
            String[] lines = fileText.split("\\n", -1);
            int idx = Math.max(0, Math.min(entry.line - 1, lines.length - 1));
            return formatLineDoc(lines, idx);
        } catch (Exception e) {
            return entry.signature.isEmpty() ? entry.name : entry.signature;
        }
    }

    private static String formatLineDoc(String[] lines, int declarationLine) {
        String signature = lines[declarationLine].trim();
        String documentation = extractPrecedingDoc(lines, declarationLine);
        return (documentation.isEmpty() ? "" : documentation + "\n\n") + signature;
    }

    private static String extractPrecedingDoc(String[] lines, int declarationLine) {
        int commentStart = declarationLine - 1;
        while (commentStart >= 0 && lines[commentStart].trim().isEmpty()) commentStart--;
        if (commentStart < 0) return "";
        String tail = lines[commentStart].trim();
        if (tail.endsWith("*/")) {
            int begin = commentStart;
            while (begin >= 0 && !lines[begin].contains("/**") && !lines[begin].contains("/*")) begin--;
            if (begin >= 0) {
                StringBuilder doc = new StringBuilder();
                for (int i = begin; i <= commentStart; i++) {
                    if (doc.length() > 0) doc.append('\n');
                    doc.append(lines[i].trim().replaceFirst("^\\* ?", ""));
                }
                return doc.toString();
            }
        } else if (tail.startsWith("//") || tail.startsWith("#")) {
            int begin = commentStart;
            while (begin > 0 && (lines[begin - 1].trim().startsWith("//") || lines[begin - 1].trim().startsWith("#"))) {
                begin--;
            }
            StringBuilder doc = new StringBuilder();
            for (int i = begin; i <= commentStart; i++) {
                if (doc.length() > 0) doc.append('\n');
                doc.append(lines[i].trim());
            }
            return doc.toString();
        }
        return "";
    }

    private static int findDeclaration(String[] lines, String symbol) {
        Pattern declaration = Pattern.compile(
                "(?<![\\w$])" + Pattern.quote(symbol) + "\\s*\\([^;{}]*\\).*");
        for (int i = 0; i < lines.length; i++) {
            String t = lines[i].trim();
            if (t.endsWith(";")) continue;
            if (SIGNATURE.matcher(lines[i]).find() && declaration.matcher(lines[i]).find()) return i;
        }
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].matches(".*\\b(class|interface|enum|record|object|type)\\s+"
                    + Pattern.quote(symbol) + "\\b.*")) return i;
        }
        return -1;
    }
}
