package com.fullaicontr;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Expands numbered snippet placeholders, file variables, and language/workspace templates. */
final class EditorSnippets {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([0-9]+)(?::([^}]*))?}");

    private EditorSnippets() { }

    static final class SnippetEntry {
        final String name;
        final String template;

        SnippetEntry(String name, String template) {
            this.name = name == null ? "" : name;
            this.template = template == null ? "" : template;
        }
    }

    static Insertion insert(String source, int selectionStart, int selectionEnd, String template) {
        return insert(source, selectionStart, selectionEnd, template, null);
    }

    static Insertion insert(String source, int selectionStart, int selectionEnd, String template, String fileName) {
        String text = source == null ? "" : source;
        int start = clamp(selectionStart, text.length());
        int end = clamp(selectionEnd, text.length());
        if (start > end) {
            int swap = start;
            start = end;
            end = swap;
        }
        String resolvedTemplate = substituteFileVars(template, fileName);
        Expansion expansion = expand(resolvedTemplate);
        String result = text.substring(0, start) + expansion.text + text.substring(end);
        List<Stop> stops = new ArrayList<>();
        for (Stop stop : expansion.stops) {
            stops.add(new Stop(start + stop.start, start + stop.end, stop.order));
        }
        return new Insertion(result, stops,
                stops.isEmpty() ? start + expansion.text.length() : stops.get(0).start);
    }

    static List<SnippetEntry> snippetsForFile(File workspaceRoot, String filePath, String indent) {
        String unit = (indent == null || indent.isEmpty()) ? "    " : indent;
        String ext = extension(filePath);
        List<SnippetEntry> list = new ArrayList<>();
        if ("kt".equals(ext) || "kts".equals(ext)) {
            list.add(new SnippetEntry("fun", "private fun ${1:name}(${2}) {\n" + unit + "${3}\n}"));
            list.add(new SnippetEntry("when", "when (${1:value}) {\n" + unit + "${2:branch} -> ${3}\n" + unit + "else -> ${4}\n}"));
            list.add(new SnippetEntry("data class", "data class ${1:Model}(val ${2:id}: ${3:String})"));
            list.add(new SnippetEntry("try/catch", "try {\n" + unit + "${1}\n} catch (e: Exception) {\n" + unit + "${2}\n}"));
        } else if ("py".equals(ext)) {
            list.add(new SnippetEntry("def", "def ${1:func}(${2}):\n" + unit + "${3:pass}"));
            list.add(new SnippetEntry("class", "class ${1:Name}:\n" + unit + "def __init__(self${2}):\n" + unit + unit + "${3:pass}"));
            list.add(new SnippetEntry("if __main__", "if __name__ == \"__main__\":\n" + unit + "${1:main()}"));
            list.add(new SnippetEntry("try/except", "try:\n" + unit + "${1}\nexcept Exception as ${2:e}:\n" + unit + "${3}"));
        } else if ("js".equals(ext) || "jsx".equals(ext) || "ts".equals(ext) || "tsx".equals(ext)) {
            list.add(new SnippetEntry("function", "function ${1:name}(${2}) {\n" + unit + "${3}\n}"));
            list.add(new SnippetEntry("const arrow", "const ${1:handler} = (${2}) => {\n" + unit + "${3}\n};"));
            list.add(new SnippetEntry("class", "export class ${1:$TM_FILENAME_BASE} {\n" + unit + "constructor(${2}) {\n" + unit + unit + "${3}\n" + unit + "}\n}"));
            list.add(new SnippetEntry("try/catch", "try {\n" + unit + "${1}\n} catch (${2:err}) {\n" + unit + "${3}\n}"));
        } else {
            list.add(new SnippetEntry("if", "if (${1:condition}) {\n" + unit + "${2}\n}"));
            list.add(new SnippetEntry("for", "for (int ${1:i} = 0; ${2:i < count}; ${3:i++}) {\n" + unit + "${4}\n}"));
            list.add(new SnippetEntry("Methode", "private void ${1:methodName}(${2}) {\n" + unit + "${3}\n}"));
            list.add(new SnippetEntry("try/catch", "try {\n" + unit + "${1}\n} catch (Exception ${2:e}) {\n" + unit + "${3}\n}"));
            list.add(new SnippetEntry("class", "public class ${1:$TM_FILENAME_BASE} {\n" + unit + "${2}\n}"));
        }
        loadWorkspaceSnippets(workspaceRoot, list);
        return list;
    }

    private static void loadWorkspaceSnippets(File workspaceRoot, List<SnippetEntry> out) {
        if (workspaceRoot == null) return;
        File snippetsFile = new File(workspaceRoot, ".fullaicontr/snippets.json");
        if (!snippetsFile.isFile() || snippetsFile.length() > 128 * 1024) return;
        try {
            String raw = new String(Files.readAllBytes(snippetsFile.toPath()), StandardCharsets.UTF_8).trim();
            if (raw.startsWith("[")) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length() && out.size() < 40; i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    String name = o.optString("name", o.optString("prefix", "")).trim();
                    String body = extractBody(o.opt("body"));
                    if (!name.isEmpty() && !body.isEmpty()) out.add(new SnippetEntry("★ " + name, body));
                }
            } else if (raw.startsWith("{")) {
                JSONObject obj = new JSONObject(raw);
                Iterator<String> keys = obj.keys();
                while (keys.hasNext() && out.size() < 40) {
                    String key = keys.next();
                    JSONObject o = obj.optJSONObject(key);
                    if (o == null) continue;
                    String body = extractBody(o.opt("body"));
                    if (!body.isEmpty()) out.add(new SnippetEntry("★ " + key, body));
                }
            }
        } catch (Exception ignored) { }
    }

    private static String extractBody(Object bodyObj) {
        if (bodyObj instanceof String) return (String) bodyObj;
        if (bodyObj instanceof JSONArray) {
            JSONArray lines = (JSONArray) bodyObj;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.length(); i++) {
                if (i > 0) sb.append('\n');
                sb.append(lines.optString(i, ""));
            }
            return sb.toString();
        }
        return "";
    }

    private static String substituteFileVars(String template, String filePath) {
        String source = template == null ? "" : template;
        if (filePath == null || filePath.isEmpty()) return source;
        int slash = Math.max(filePath.lastIndexOf('/'), filePath.lastIndexOf('\\'));
        String base = slash >= 0 ? filePath.substring(slash + 1) : filePath;
        int dot = base.lastIndexOf('.');
        String stem = dot > 0 ? base.substring(0, dot) : base;
        return source.replace("$TM_FILENAME_BASE", stem).replace("$TM_FILENAME", base);
    }

    private static String extension(String fileName) {
        if (fileName == null) return "";
        int slash = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
        String base = slash >= 0 ? fileName.substring(slash + 1) : fileName;
        int dot = base.lastIndexOf('.');
        if (dot < 0 || dot == base.length() - 1) return "";
        return base.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static Expansion expand(String source) {
        StringBuilder text = new StringBuilder();
        List<Stop> stops = new ArrayList<>();
        Matcher matcher = PLACEHOLDER.matcher(source);
        int previous = 0;
        while (matcher.find()) {
            text.append(source, previous, matcher.start());
            int start = text.length();
            String value = matcher.group(2);
            if (value != null) text.append(value);
            stops.add(new Stop(start, text.length(), Integer.parseInt(matcher.group(1))));
            previous = matcher.end();
        }
        text.append(source.substring(previous));
        Collections.sort(stops, Comparator.comparingInt(stop -> stop.order));
        return new Expansion(text.toString(), stops);
    }

    private static int clamp(int value, int length) {
        return Math.max(0, Math.min(value, length));
    }

    static final class Stop {
        int start;
        int end;
        final int order;

        Stop(int start, int end) { this(start, end, 0); }

        Stop(int start, int end, int order) {
            this.start = start;
            this.end = end;
            this.order = order;
        }
    }

    static final class Insertion {
        final String text;
        final List<Stop> stops;
        final int cursor;

        Insertion(String text, List<Stop> stops, int cursor) {
            this.text = text;
            this.stops = stops;
            this.cursor = cursor;
        }
    }

    private static final class Expansion {
        final String text;
        final List<Stop> stops;

        Expansion(String text, List<Stop> stops) {
            this.text = text;
            this.stops = stops;
        }
    }
}
