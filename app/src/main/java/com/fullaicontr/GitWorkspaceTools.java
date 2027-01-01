package com.fullaicontr;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local Git-style change and hunk staging helpers for projects without an embedded native Git client. */
public final class GitWorkspaceTools {
    private static final Pattern HUNK_HEADER = Pattern.compile(
            "^@@ -(\\d+)(?:,(\\d+))? \\+(\\d+)(?:,(\\d+))? @@(.*)$");

    private GitWorkspaceTools() { }

    public static final class Hunk {
        public final String path;
        public final String kind;
        public final String patch;

        Hunk(String path, String kind, String patch) {
            this.path = path;
            this.kind = kind;
            this.patch = patch;
        }
    }

    /** Single @@ hunk inside a modified/added/deleted file for partial staging (g07-git-hunk-workflow). */
    public static final class PatchHunk {
        public final String path;
        public final String kind;
        public final int hunkIndex;
        public final int totalHunks;
        public final int oldStart;
        public final int oldCount;
        public final int newStart;
        public final int newCount;
        public final String header;
        public final String patch;

        PatchHunk(String path, String kind, int hunkIndex, int totalHunks,
                  int oldStart, int oldCount, int newStart, int newCount,
                  String header, String patch) {
            this.path = path;
            this.kind = kind;
            this.hunkIndex = hunkIndex;
            this.totalHunks = totalHunks;
            this.oldStart = oldStart;
            this.oldCount = oldCount;
            this.newStart = newStart;
            this.newCount = newCount;
            this.header = header;
            this.patch = patch;
        }

        public String id() {
            return path + "#" + hunkIndex + ":" + header;
        }

        public String label() {
            return "[" + kind + "] " + path + " (Hunk " + (hunkIndex + 1) + "/" + totalHunks + ") " + header;
        }
    }

    public static final class Conflict {
        public final String path;
        public final int startLine;
        public final int conflictCount;

        Conflict(String path, int startLine, int conflictCount) {
            this.path = path;
            this.startLine = startLine;
            this.conflictCount = conflictCount;
        }
    }

    public static List<Hunk> hunks(Workspace ws, Map<String, String> baseline) throws IOException {
        if (ws == null) throw new IOException("Workspace fehlt");
        Map<String, String> local = PushSnapshot.scanGit(ws, ws.getActiveProject());
        TreeMap<String, String> base = baseline == null ? new TreeMap<>() : new TreeMap<>(baseline);
        List<Hunk> result = new ArrayList<>();
        for (String path : allPaths(base, local)) {
            String before = base.get(path);
            String after = local.get(path);
            if (before == null && after != null)
                result.add(new Hunk(path, "added", DiffUtil.unifiedDiff("", after, path)));
            else if (before != null && after == null)
                result.add(new Hunk(path, "deleted", DiffUtil.unifiedDiff(before, "", path)));
            else if (!before.equals(after))
                result.add(new Hunk(path, "changed", DiffUtil.unifiedDiff(before, after, path)));
        }
        Collections.sort(result, (a, b) -> a.path.compareToIgnoreCase(b.path));
        return result;
    }

    /** Splits all changed/added/deleted files into individual @@ PatchHunk entries. */
    public static List<PatchHunk> filePatchHunks(Workspace ws, Map<String, String> baseline) throws IOException {
        List<Hunk> fileHunks = hunks(ws, baseline);
        List<PatchHunk> result = new ArrayList<>();
        for (Hunk fileHunk : fileHunks) {
            result.addAll(splitPatchHunks(fileHunk.path, fileHunk.kind, fileHunk.patch));
        }
        return result;
    }

    public static List<PatchHunk> splitPatchHunks(String path, String unifiedDiff) {
        return splitPatchHunks(path, "changed", unifiedDiff);
    }

    public static List<PatchHunk> splitPatchHunks(String path, String kind, String unifiedDiff) {
        if (unifiedDiff == null || unifiedDiff.trim().isEmpty()) return Collections.emptyList();
        String safePath = path == null ? "" : path;
        String safeKind = kind == null ? "changed" : kind;
        String[] lines = unifiedDiff.replace("\r\n", "\n").split("\n", -1);
        List<int[]> parsedHeaders = new ArrayList<>();
        List<String> headerStrings = new ArrayList<>();
        List<List<String>> hunkBodies = new ArrayList<>();

        List<String> currentBody = null;
        for (String line : lines) {
            if (line.startsWith("--- ") || line.startsWith("+++ ")) continue;
            if ("… (gekürzt)".equals(line)) continue;
            Matcher m = HUNK_HEADER.matcher(line);
            if (m.matches()) {
                int oldStart = Integer.parseInt(m.group(1));
                int oldCount = m.group(2) == null ? 1 : Integer.parseInt(m.group(2));
                int newStart = Integer.parseInt(m.group(3));
                int newCount = m.group(4) == null ? 1 : Integer.parseInt(m.group(4));
                parsedHeaders.add(new int[]{oldStart, oldCount, newStart, newCount});
                headerStrings.add(line);
                currentBody = new ArrayList<>();
                hunkBodies.add(currentBody);
            } else if (currentBody != null) {
                if (line.startsWith(" ") || line.startsWith("-") || line.startsWith("+")) {
                    currentBody.add(line);
                }
            }
        }

        int total = parsedHeaders.size();
        List<PatchHunk> out = new ArrayList<>(total);
        for (int i = 0; i < total; i++) {
            int[] meta = parsedHeaders.get(i);
            String hdr = headerStrings.get(i);
            StringBuilder patch = new StringBuilder();
            patch.append("--- a/").append(safePath).append('\n')
                    .append("+++ b/").append(safePath).append('\n')
                    .append(hdr);
            for (String bodyLine : hunkBodies.get(i)) {
                patch.append('\n').append(bodyLine);
            }
            out.add(new PatchHunk(safePath, safeKind, i, total,
                    meta[0], meta[1], meta[2], meta[3], hdr, patch.toString()));
        }
        return out;
    }

    /**
     * Reconstructs staged file content by applying only the selected hunk indices onto baselineContent.
     * Unselected hunks remain at baselineContent.
     */
    public static String applySelectedHunks(String baselineContent, String workingContent,
                                            List<PatchHunk> fileHunks, Set<Integer> selectedIndices) {
        String base = baselineContent == null ? "" : baselineContent;
        String work = workingContent == null ? "" : workingContent;
        Set<Integer> selected = selectedIndices == null ? Collections.<Integer>emptySet() : selectedIndices;
        if (selected.isEmpty() || fileHunks == null || fileHunks.isEmpty()) {
            return base;
        }
        boolean allSelected = true;
        for (PatchHunk hunk : fileHunks) {
            if (!selected.contains(hunk.hunkIndex)) {
                allSelected = false;
                break;
            }
        }
        if (allSelected) return work;

        String[] baseLines = DiffUtil.linesOf(base);
        List<String> out = new ArrayList<>();
        int cursor = 0;

        for (PatchHunk hunk : fileHunks) {
            int startIdx = hunk.oldCount > 0
                    ? Math.max(0, hunk.oldStart - 1)
                    : Math.max(0, hunk.oldStart);
            startIdx = Math.min(startIdx, baseLines.length);

            while (cursor < startIdx) {
                out.add(baseLines[cursor++]);
            }

            if (selected.contains(hunk.hunkIndex)) {
                String[] patchLines = hunk.patch.replace("\r\n", "\n").split("\n", -1);
                for (String pl : patchLines) {
                    if (pl.startsWith("--- ") || pl.startsWith("+++ ") || pl.startsWith("@@ ")) continue;
                    if (pl.startsWith(" ")) {
                        out.add(pl.substring(1));
                        if (cursor < baseLines.length) cursor++;
                    } else if (pl.startsWith("-")) {
                        if (cursor < baseLines.length) cursor++;
                    } else if (pl.startsWith("+")) {
                        out.add(pl.substring(1));
                    }
                }
            } else {
                int endIdx = Math.min(baseLines.length, startIdx + hunk.oldCount);
                while (cursor < endIdx) {
                    out.add(baseLines[cursor++]);
                }
            }
        }

        while (cursor < baseLines.length) {
            out.add(baseLines[cursor++]);
        }

        if (out.isEmpty()) return "";
        String joined = String.join("\n", out);
        boolean keepTrailingNewline = base.endsWith("\n") || work.endsWith("\n");
        return keepTrailingNewline ? joined + "\n" : joined;
    }

    public static String previewStagedPatch(String baselineContent, String workingContent,
                                            List<PatchHunk> fileHunks, Set<Integer> selectedIndices,
                                            String path) {
        String base = baselineContent == null ? "" : baselineContent;
        String staged = applySelectedHunks(base, workingContent, fileHunks, selectedIndices);
        return DiffUtil.unifiedDiff(base, staged, path == null ? "file" : path);
    }

    public static String statusText(PushSnapshot.Diff diff) {
        if (diff == null) return "Kein Änderungsvergleich verfügbar.";
        if (diff.isEmpty()) return "Keine Änderungen gegenüber dem gespeicherten Push-Snapshot.";
        StringBuilder out = new StringBuilder("Änderungen gegenüber dem letzten Push: ")
                .append(diff.summary());
        appendPaths(out, "NEU", diff.added);
        appendPaths(out, "GEÄNDERT", diff.changed);
        appendPaths(out, "GELÖSCHT", diff.deleted);
        return out.toString().trim();
    }

    private static void appendPaths(StringBuilder out, String label, List<String> paths) {
        for (String path : paths) out.append('\n').append('[').append(label).append("] ").append(path);
    }

    private static List<String> allPaths(Map<String, String> a, Map<String, String> b) {
        TreeMap<String, Boolean> paths = new TreeMap<>();
        for (String path : a.keySet()) paths.put(path, true);
        for (String path : b.keySet()) paths.put(path, true);
        return new ArrayList<>(paths.keySet());
    }

    public static List<Conflict> findConflicts(Workspace ws) throws IOException {
        List<Conflict> result = new ArrayList<>();
        for (File file : WorkspaceIdeTools.sourceFiles(ws)) {
            String content = ws.readFile(file);
            String[] lines = content.split("\\n", -1);
            int count = 0, start = -1;
            for (int i = 0; i < lines.length; i++) {
                if (lines[i].startsWith("<<<<<<< ")) {
                    if (start < 0) start = i + 1;
                    count++;
                }
            }
            if (count > 0) result.add(new Conflict(ws.relPath(file), start, count));
        }
        return result;
    }

    public static String resolveConflict(String content, boolean keepLocal) {
        if (content == null) return "";
        String[] lines = content.split("\\n", -1);
        StringBuilder result = new StringBuilder();
        int state = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (i == lines.length - 1 && line.isEmpty()) break;
            if (line.startsWith("<<<<<<< ")) { state = 1; continue; }
            if (line.startsWith("=======") && state == 1) { state = 2; continue; }
            if (line.startsWith(">>>>>>> ") && (state == 1 || state == 2)) { state = 0; continue; }
            if (state == 1 && keepLocal) result.append(line).append('\n');
            if (state == 2 && !keepLocal) result.append(line).append('\n');
            if (state == 0) result.append(line).append('\n');
        }
        if (result.length() > 0 && content.endsWith("\n") == false)
            return result.substring(0, Math.max(0, result.length() - 1));
        return result.toString();
    }

    public enum ConflictChoice {
        KEEP_LOCAL, KEEP_REMOTE, KEEP_BOTH
    }

    public static final class ThreeWayMergeResult {
        public final String mergedContent;
        public final int conflictCount;

        ThreeWayMergeResult(String mergedContent, int conflictCount) {
            this.mergedContent = mergedContent == null ? "" : mergedContent;
            this.conflictCount = conflictCount;
        }

        public boolean hasConflicts() {
            return conflictCount > 0;
        }
    }

    /** Line-level three-way merge using base-anchored LCS alignment (g09-three-way-merge). */
    public static ThreeWayMergeResult threeWayMerge(String base, String local, String remote,
                                                    String localLabel, String remoteLabel) {
        String safeBase = base == null ? "" : base;
        String safeLocal = local == null ? "" : local;
        String safeRemote = remote == null ? "" : remote;
        String lTag = (localLabel == null || localLabel.trim().isEmpty()) ? "LOCAL" : localLabel.trim();
        String rTag = (remoteLabel == null || remoteLabel.trim().isEmpty()) ? "REMOTE" : remoteLabel.trim();

        String[] bLines = DiffUtil.linesOf(safeBase);
        String[] lLines = DiffUtil.linesOf(safeLocal);
        String[] rLines = DiffUtil.linesOf(safeRemote);

        int[] bToL = lcsMatchMap(bLines, lLines);
        int[] bToR = lcsMatchMap(bLines, rLines);

        List<String> out = new ArrayList<>();
        int conflicts = 0;
        int bPos = 0, lPos = 0, rPos = 0;

        while (bPos < bLines.length || lPos < lLines.length || rPos < rLines.length) {
            int anchorB = bPos;
            while (anchorB < bLines.length && (bToL[anchorB] < 0 || bToR[anchorB] < 0)) {
                anchorB++;
            }
            int nextL = anchorB < bLines.length ? bToL[anchorB] : lLines.length;
            int nextR = anchorB < bLines.length ? bToR[anchorB] : rLines.length;

            if (anchorB > bPos || nextL > lPos || nextR > rPos) {
                List<String> bSeg = slice(bLines, bPos, anchorB);
                List<String> lSeg = slice(lLines, lPos, nextL);
                List<String> rSeg = slice(rLines, rPos, nextR);
                if (lSeg.equals(bSeg)) {
                    out.addAll(rSeg);
                } else if (rSeg.equals(bSeg) || lSeg.equals(rSeg)) {
                    out.addAll(lSeg);
                } else {
                    conflicts++;
                    out.add("<<<<<<< " + lTag);
                    out.addAll(lSeg);
                    out.add("=======");
                    out.addAll(rSeg);
                    out.add(">>>>>>> " + rTag);
                }
            }

            if (anchorB < bLines.length) {
                out.add(bLines[anchorB]);
                bPos = anchorB + 1;
                lPos = nextL + 1;
                rPos = nextR + 1;
            } else {
                break;
            }
        }

        if (out.isEmpty()) return new ThreeWayMergeResult("", conflicts);
        String joined = String.join("\n", out);
        boolean nl = safeLocal.endsWith("\n") || safeRemote.endsWith("\n") || safeBase.endsWith("\n");
        return new ThreeWayMergeResult(nl ? joined + "\n" : joined, conflicts);
    }

    /** Resolves only the 0-based conflictIndex block while preserving other conflict markers. */
    public static String resolveConflictAt(String content, int conflictIndex, ConflictChoice choice) {
        if (content == null) return "";
        if (choice == null || conflictIndex < 0) return content;
        String[] lines = content.split("\\n", -1);
        int limit = (lines.length > 0 && lines[lines.length - 1].isEmpty() && content.endsWith("\n"))
                ? lines.length - 1 : lines.length;
        StringBuilder out = new StringBuilder();
        int currentConflict = -1;
        int state = 0;
        for (int i = 0; i < limit; i++) {
            String line = lines[i];
            if (line.startsWith("<<<<<<< ")) {
                currentConflict++;
                if (currentConflict == conflictIndex) {
                    state = 1;
                    continue;
                }
            } else if (line.startsWith("=======") && state == 1 && currentConflict == conflictIndex) {
                state = 2;
                continue;
            } else if (line.startsWith(">>>>>>> ") && (state == 1 || state == 2) && currentConflict == conflictIndex) {
                state = 0;
                continue;
            }

            boolean keep = state == 0
                    || (state == 1 && (choice == ConflictChoice.KEEP_LOCAL || choice == ConflictChoice.KEEP_BOTH))
                    || (state == 2 && (choice == ConflictChoice.KEEP_REMOTE || choice == ConflictChoice.KEEP_BOTH));
            if (keep) {
                if (out.length() > 0) out.append('\n');
                out.append(line);
            }
        }
        if (content.endsWith("\n") && out.length() > 0) out.append('\n');
        return out.toString();
    }

    private static List<String> slice(String[] arr, int start, int end) {
        List<String> list = new ArrayList<>();
        for (int i = start; i < end && i < arr.length; i++) list.add(arr[i]);
        return list;
    }

    private static int[] lcsMatchMap(String[] a, String[] b) {
        int m = a.length, n = b.length;
        int[] map = new int[m];
        for (int i = 0; i < m; i++) map[i] = -1;
        if (m == 0 || n == 0 || (long) m * n > 400_000L) {
            return map;
        }
        int[][] dp = new int[m + 1][n + 1];
        for (int i = m - 1; i >= 0; i--) {
            for (int j = n - 1; j >= 0; j--) {
                if (a[i].equals(b[j])) dp[i][j] = 1 + dp[i + 1][j + 1];
                else dp[i][j] = Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }
        int i = 0, j = 0;
        while (i < m && j < n) {
            if (a[i].equals(b[j])) {
                map[i] = j;
                i++;
                j++;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                i++;
            } else {
                j++;
            }
        }
        return map;
    }
}
