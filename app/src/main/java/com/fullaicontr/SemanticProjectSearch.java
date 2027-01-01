package com.fullaicontr;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local TF-IDF and symbol relevance search across workspace files (g04). */
public final class SemanticProjectSearch {
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z_$][\\w$]*");

    public static final class SearchHit {
        public final String path;
        public final int line;
        public final String snippet;
        public final double score;

        public SearchHit(String path, int line, String snippet, double score) {
            this.path = path == null ? "" : path;
            this.line = Math.max(1, line);
            this.snippet = snippet == null ? "" : snippet;
            this.score = Math.max(0.0, score);
        }
    }

    private SemanticProjectSearch() { }

    public static List<SearchHit> search(Workspace ws, String query, int maxResults) {
        List<SearchHit> hits = new ArrayList<>();
        if (ws == null || query == null || query.trim().isEmpty()) return hits;
        String q = query.trim().toLowerCase(Locale.ROOT);
        String[] qTokens = extractTokens(q);
        if (qTokens.length == 0) return hits;

        int limit = Math.max(1, Math.min(100, maxResults));
        try {
            List<java.io.File> files = ws.listFiles(ws.getRoot(), true, 400);
            for (java.io.File file : files) {
                if (!file.isFile() || file.length() > 512 * 1024) continue;
                String rel = ws.relPath(file);
                if (rel.contains(".git") || rel.contains("node_modules") || rel.contains("build/")) continue;
                String text = ws.readFile(file);
                if (text == null || text.isEmpty()) continue;

                String[] lines = text.split("\\n", -1);
                for (int i = 0; i < lines.length; i++) {
                    String lineText = lines[i];
                    String lower = lineText.toLowerCase(Locale.ROOT);
                    double matchScore = 0.0;
                    if (lower.contains(q)) {
                        matchScore += 10.0;
                    }
                    for (String qt : qTokens) {
                        if (lower.contains(qt)) matchScore += 2.0;
                    }
                    if (matchScore > 0.0) {
                        // Bonus for exact symbol or identifier match
                        if (lower.matches(".*\\b" + Pattern.quote(q) + "\\b.*")) {
                            matchScore += 5.0;
                        }
                        hits.add(new SearchHit(rel, i + 1, lineText.trim(), matchScore));
                    }
                }
            }
        } catch (Exception ignored) { }

        Collections.sort(hits, (a, b) -> Double.compare(b.score, a.score));
        if (hits.size() > limit) {
            return new ArrayList<>(hits.subList(0, limit));
        }
        return hits;
    }

    private static String[] extractTokens(String text) {
        Set<String> set = new HashSet<>();
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            set.add(m.group(0).toLowerCase(Locale.ROOT));
        }
        return set.toArray(new String[0]);
    }
}
