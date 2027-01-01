package com.fullaicontr;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.w3c.dom.Document;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringReader;
import java.io.StringWriter;
import org.xml.sax.InputSource;

/** Bounded local formatters for common structured-text editor buffers. */
final class EditorFormatting {
    private EditorFormatting() { }

    static String formatJson(String source) throws Exception {
        String text = source == null ? "" : source;
        JSONTokener tokener = new JSONTokener(text);
        Object value = tokener.nextValue();
        if (tokener.nextClean() != 0) throw new IllegalArgumentException("Trailing JSON content");
        if (value instanceof JSONObject || value instanceof JSONArray) return prettyJson(value, 0);
        if (value instanceof String) return JSONObject.quote((String) value);
        return value.toString();
    }


    private static String prettyJson(Object value, int depth) {
        if (value == null || value == JSONObject.NULL) return "null";

        if (value instanceof String) {
            return JSONObject.quote((String) value);
        }

        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }

        String indent = jsonIndent(depth);
        String childIndent = jsonIndent(depth + 1);

        if (value instanceof JSONObject) {
            JSONObject object = (JSONObject) value;
            java.util.Iterator<String> keys = object.keys();

            if (!keys.hasNext()) return "{}";

            StringBuilder out = new StringBuilder("{\n");
            boolean first = true;

            while (keys.hasNext()) {
                String key = keys.next();

                if (!first) out.append(",\n");
                first = false;

                out.append(childIndent)
                   .append(JSONObject.quote(key))
                   .append(": ")
                   .append(prettyJson(object.opt(key), depth + 1));
            }

            return out.append("\n").append(indent).append("}").toString();
        }

        if (value instanceof JSONArray) {
            JSONArray array = (JSONArray) value;

            if (array.length() == 0) return "[]";

            StringBuilder out = new StringBuilder("[\n");

            for (int i = 0; i < array.length(); i++) {
                if (i > 0) out.append(",\n");

                out.append(childIndent)
                   .append(prettyJson(array.opt(i), depth + 1));
            }

            return out.append("\n").append(indent).append("]").toString();
        }

        return JSONObject.quote(String.valueOf(value));
    }

    private static String jsonIndent(int depth) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < depth * 2; i++) out.append(' ');
        return out.toString();
    }

    static String formatXml(String source) throws Exception {
        String text = source == null ? "" : source;
        DocumentBuilderFactory documentFactory = DocumentBuilderFactory.newInstance();
        documentFactory.setNamespaceAware(true);
        documentFactory.setXIncludeAware(false);
        documentFactory.setExpandEntityReferences(false);
        documentFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        documentFactory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        documentFactory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        documentFactory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        documentFactory.setAttribute(
                "http://javax.xml.XMLConstants/property/accessExternalDTD", "");
        documentFactory.setAttribute(
                "http://javax.xml.XMLConstants/property/accessExternalSchema", "");
        Document document = documentFactory.newDocumentBuilder()
                .parse(new InputSource(new StringReader(text)));

        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        transformerFactory.setAttribute(
                "http://javax.xml.XMLConstants/property/accessExternalDTD", "");
        transformerFactory.setAttribute(
                "http://javax.xml.XMLConstants/property/accessExternalStylesheet", "");
        Transformer transformer = transformerFactory.newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION,
                text.trim().startsWith("<?xml") ? "no" : "yes");
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        StringWriter output = new StringWriter();
        transformer.transform(new DOMSource(document), new StreamResult(output));
        return output.toString().trim();
    }

    static String formatWhitespace(String source) {
        if (source == null || source.isEmpty()) return "";
        String newline = source.contains("\r\n") ? "\r\n" : "\n";
        String normalized = source.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalized.split("\n", -1);
        StringBuilder formatted = new StringBuilder(normalized.length());
        int lastContentLine = lines.length - 1;
        while (lastContentLine >= 0 && lines[lastContentLine].trim().isEmpty()) lastContentLine--;
        for (int i = 0; i <= lastContentLine; i++) {
            int end = lines[i].length();
            while (end > 0 && (lines[i].charAt(end - 1) == ' '
                    || lines[i].charAt(end - 1) == '\t')) end--;
            formatted.append(lines[i], 0, end).append(newline);
        }
        return formatted.toString();
    }

    static String formatForFile(String fileName, String source, int indentSize, boolean useSpaces) throws Exception {
        String text = source == null ? "" : source;
        String ext = extension(fileName);
        if ("json".equals(ext)) return formatJson(text);
        if ("xml".equals(ext) || "xsd".equals(ext) || "xsl".equals(ext)
                || "svg".equals(ext) || "xhtml".equals(ext)) return formatXml(text);
        if ("java".equals(ext) || "kt".equals(ext) || "kts".equals(ext)
                || "js".equals(ext) || "jsx".equals(ext) || "ts".equals(ext)
                || "tsx".equals(ext) || "css".equals(ext) || "scss".equals(ext)
                || "gradle".equals(ext)) {
            return formatBraceCode(text, indentSize, useSpaces);
        }
        return formatWhitespace(text);
    }

    static String formatBraceCode(String source, int indentSize, boolean useSpaces) {
        if (source == null || source.isEmpty()) return "";
        String newline = source.contains("\r\n") ? "\r\n" : "\n";
        String normalized = source.replace("\r\n", "\n").replace('\r', '\n');
        int unitSize = Math.max(1, Math.min(8, indentSize));
        StringBuilder unitSb = new StringBuilder();
        if (!useSpaces) {
            unitSb.append('\t');
        } else {
            for (int i = 0; i < unitSize; i++) unitSb.append(' ');
        }
        String unit = unitSb.toString();

        String[] lines = normalized.split("\n", -1);
        int lastContent = lines.length - 1;
        while (lastContent >= 0 && lines[lastContent].trim().isEmpty()) lastContent--;
        if (lastContent < 0) return "";

        StringBuilder out = new StringBuilder(normalized.length());
        int depth = 0;
        boolean inBlockComment = false;
        boolean prevBlank = false;
        for (int i = 0; i <= lastContent; i++) {
            String trimmed = stripTrailing(lines[i]).trim();
            if (trimmed.isEmpty()) {
                if (!prevBlank && out.length() > 0) {
                    out.append(newline);
                    prevBlank = true;
                }
                continue;
            }
            prevBlank = false;

            int leadingCloses = 0;
            if (!inBlockComment) {
                for (int k = 0; k < trimmed.length(); k++) {
                    char ch = trimmed.charAt(k);
                    if (ch == '}') leadingCloses++;
                    else if (!Character.isWhitespace(ch)) break;
                }
            }
            int lineDepth = Math.max(0, depth - leadingCloses);
            if (!inBlockComment) {
                for (int d = 0; d < lineDepth; d++) out.append(unit);
                out.append(trimmed).append(newline);
            } else {
                // Keep relative comment indentation cleaned of trailing whitespace
                out.append(stripTrailing(lines[i])).append(newline);
            }

            int[] stateDelta = analyzeBracesAndComment(trimmed, inBlockComment);
            depth = Math.max(0, depth + stateDelta[0]);
            inBlockComment = stateDelta[1] == 1;
        }
        return out.toString();
    }

    private static int[] analyzeBracesAndComment(String trimmed, boolean startedInBlock) {
        boolean inBlock = startedInBlock;
        boolean inSingle = false;
        boolean inDouble = false;
        int delta = 0;
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            char next = i + 1 < trimmed.length() ? trimmed.charAt(i + 1) : '\0';
            if (inBlock) {
                if (c == '*' && next == '/') {
                    inBlock = false;
                    i++;
                }
                continue;
            }
            if (c == '\\' && (inSingle || inDouble)) {
                i++;
                continue;
            }
            if (!inDouble && c == '\'') {
                inSingle = !inSingle;
            } else if (!inSingle && c == '"') {
                inDouble = !inDouble;
            } else if (!inSingle && !inDouble) {
                if (c == '/' && next == '/') break;
                if (c == '/' && next == '*') {
                    inBlock = true;
                    i++;
                    continue;
                }
                if (c == '{') delta++;
                else if (c == '}') delta--;
            }
        }
        return new int[]{delta, inBlock ? 1 : 0};
    }

    private static String stripTrailing(String s) {
        int end = s.length();
        while (end > 0 && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '\t')) end--;
        return s.substring(0, end);
    }

    private static String extension(String fileName) {
        if (fileName == null) return "";
        int slash = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
        String base = slash >= 0 ? fileName.substring(slash + 1) : fileName;
        int dot = base.lastIndexOf('.');
        if (dot < 0 || dot == base.length() - 1) return "";
        return base.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
    }
}
