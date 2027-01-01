package com.fullaicontr;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Multi-cursor span selection and batch text transformations (k30-multicursor). */
final class EditorMultiEdit {
    private EditorMultiEdit() { }

    static final class Span {
        final int start;
        final int end;

        Span(int start, int end) {
            this.start = Math.max(0, Math.min(start, end));
            this.end = Math.max(0, Math.max(start, end));
        }

        int length() {
            return end - start;
        }
    }

    static final class MultiSelection {
        final String target;
        final List<Span> spans;
        final boolean wrappedOrComplete;

        MultiSelection(String target, List<Span> spans, boolean wrappedOrComplete) {
            this.target = target == null ? "" : target;
            this.spans = spans == null ? new ArrayList<>() : spans;
            this.wrappedOrComplete = wrappedOrComplete;
        }
    }

    static int countOccurrences(String text, String target) {
        if (text == null || target == null || target.isEmpty()) return 0;
        int count = 0;
        int from = 0;
        while (true) {
            int found = text.indexOf(target, from);
            if (found < 0) return count;
            count++;
            from = found + target.length();
        }
    }

    static Result replaceAll(String text, String target, String replacement) {
        String source = text == null ? "" : text;
        if (target == null || target.isEmpty())
            return new Result(source, 0, 0);
        String value = replacement == null ? "" : replacement;
        StringBuilder output = new StringBuilder(source.length());
        int from = 0;
        int count = 0;
        int cursor = 0;
        while (true) {
            int found = source.indexOf(target, from);
            if (found < 0) {
                output.append(source, from, source.length());
                break;
            }
            output.append(source, from, found).append(value);
            if (count == 0) cursor = output.length();
            count++;
            from = found + target.length();
        }
        return new Result(count == 0 ? source : output.toString(), count, cursor);
    }

    static MultiSelection selectNextOccurrence(String text, List<Span> existing, int cursor) {
        String source = text == null ? "" : text;
        List<Span> spans = new ArrayList<>();
        if (existing != null) spans.addAll(existing);
        String target = "";
        if (spans.isEmpty()) {
            target = EditorQuickInfo.identifierAt(source, cursor);
            if (target.isEmpty()) return new MultiSelection("", spans, false);
            int idx = findIdentifierBoundsStart(source, cursor);
            if (idx >= 0) {
                spans.add(new Span(idx, idx + target.length()));
                return new MultiSelection(target, spans, false);
            }
        } else {
            Span first = spans.get(0);
            if (first.end <= source.length()) target = source.substring(first.start, first.end);
        }
        if (target.isEmpty()) return new MultiSelection("", spans, false);

        int searchFrom = spans.isEmpty() ? 0 : spans.get(spans.size() - 1).end;
        int next = source.indexOf(target, searchFrom);
        if (next < 0) next = source.indexOf(target, 0);
        if (next < 0) return new MultiSelection(target, spans, true);

        Span candidate = new Span(next, next + target.length());
        for (Span s : spans) {
            if (s.start == candidate.start && s.end == candidate.end) {
                return new MultiSelection(target, spans, true);
            }
        }
        spans.add(candidate);
        return new MultiSelection(target, spans, false);
    }

    static List<Span> selectAllOccurrences(String text, String target) {
        List<Span> spans = new ArrayList<>();
        if (text == null || target == null || target.isEmpty()) return spans;
        int from = 0;
        while (true) {
            int found = text.indexOf(target, from);
            if (found < 0) break;
            spans.add(new Span(found, found + target.length()));
            from = found + target.length();
        }
        return spans;
    }

    static Result applyToSpans(String text, List<Span> rawSpans, String replacement) {
        String source = text == null ? "" : text;
        if (rawSpans == null || rawSpans.isEmpty()) return new Result(source, 0, 0);
        String value = replacement == null ? "" : replacement;

        List<Span> sorted = new ArrayList<>(rawSpans);
        Collections.sort(sorted, Comparator.comparingInt(s -> s.start));
        StringBuilder out = new StringBuilder(source);
        int applied = 0;
        int lastStart = Integer.MAX_VALUE;
        for (int i = sorted.size() - 1; i >= 0; i--) {
            Span s = sorted.get(i);
            if (s.end > out.length() || s.end > lastStart) continue;
            out.replace(s.start, s.end, value);
            lastStart = s.start;
            applied++;
        }
        int firstCursor = Math.min(out.length(), sorted.get(0).start + value.length());
        return new Result(out.toString(), applied, firstCursor);
    }

    static Result insertPrefixSuffixOnLines(String text, int startLine1, int endLine1, String prefix, String suffix) {
        String source = text == null ? "" : text;
        String pre = prefix == null ? "" : prefix;
        String suf = suffix == null ? "" : suffix;
        String[] lines = source.split("\\n", -1);
        int lo = Math.max(1, Math.min(startLine1, endLine1)) - 1;
        int hi = Math.min(lines.length - 1, Math.max(startLine1, endLine1) - 1);
        int count = 0;
        int cursor = 0;
        StringBuilder out = new StringBuilder(source.length() + (hi - lo + 1) * (pre.length() + suf.length()));
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) out.append('\n');
            if (i >= lo && i <= hi) {
                if (count == 0) cursor = out.length() + pre.length();
                out.append(pre).append(lines[i]).append(suf);
                count++;
            } else {
                out.append(lines[i]);
            }
        }
        return new Result(out.toString(), count, cursor);
    }

    private static int findIdentifierBoundsStart(String source, int cursor) {
        int pos = Math.max(0, Math.min(cursor, source.length()));
        int start = pos;
        if (start == source.length() || (start < source.length() && !Character.isJavaIdentifierPart(source.charAt(start)))) {
            start--;
        }
        while (start >= 0 && Character.isJavaIdentifierPart(source.charAt(start))) start--;
        return start + 1;
    }

    static final class Result {
        final String text;
        final int replacements;
        final int cursor;

        Result(String text, int replacements, int cursor) {
            this.text = text;
            this.replacements = replacements;
            this.cursor = cursor;
        }
    }
}
