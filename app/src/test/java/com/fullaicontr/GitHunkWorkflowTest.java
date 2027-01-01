package com.fullaicontr;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GitHunkWorkflowTest {

    private static String numberedLines(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= count; i++) {
            sb.append("line ").append(i).append('\n');
        }
        return sb.toString();
    }

    @Test
    public void splitsMultiHunkDiffAndStagesOnlySelectedHunk() {
        String baseline = numberedLines(20);
        String working = baseline
                .replace("line 2\n", "line 2 MODIFIED\n")
                .replace("line 18\n", "line 18 MODIFIED\n");

        String unified = DiffUtil.unifiedDiff(baseline, working, "App.java");
        List<GitWorkspaceTools.PatchHunk> hunks =
                GitWorkspaceTools.splitPatchHunks("App.java", "changed", unified);

        assertEquals(2, hunks.size());
        assertEquals(0, hunks.get(0).hunkIndex);
        assertEquals(1, hunks.get(1).hunkIndex);
        assertEquals(2, hunks.get(0).totalHunks);

        // Stage ONLY the first hunk (line 2), leaving line 18 unmodified
        Set<Integer> onlyFirst = new HashSet<>(Collections.singletonList(0));
        String stagedFirst = GitWorkspaceTools.applySelectedHunks(baseline, working, hunks, onlyFirst);
        assertTrue(stagedFirst.contains("line 2 MODIFIED"));
        assertTrue(stagedFirst.contains("line 18\n"));
        assertFalse(stagedFirst.contains("line 18 MODIFIED"));

        // Stage ONLY the second hunk (line 18), leaving line 2 unmodified
        Set<Integer> onlySecond = new HashSet<>(Collections.singletonList(1));
        String stagedSecond = GitWorkspaceTools.applySelectedHunks(baseline, working, hunks, onlySecond);
        assertTrue(stagedSecond.contains("line 2\n"));
        assertFalse(stagedSecond.contains("line 2 MODIFIED"));
        assertTrue(stagedSecond.contains("line 18 MODIFIED"));

        // Stage both hunks -> matches working copy
        Set<Integer> both = new HashSet<>(Arrays.asList(0, 1));
        assertEquals(working, GitWorkspaceTools.applySelectedHunks(baseline, working, hunks, both));

        // Stage none -> matches baseline
        assertEquals(baseline, GitWorkspaceTools.applySelectedHunks(baseline, working, hunks, Collections.<Integer>emptySet()));
    }

    @Test
    public void previewStagedPatchEmitsValidUnifiedDiffForPartialSelection() {
        String baseline = numberedLines(18);
        String working = baseline
                .replace("line 1\n", "line 1 A\n")
                .replace("line 17\n", "line 17 B\n");

        List<GitWorkspaceTools.PatchHunk> hunks = GitWorkspaceTools.splitPatchHunks(
                "Main.java", "changed", DiffUtil.unifiedDiff(baseline, working, "Main.java"));
        assertEquals(2, hunks.size());

        String preview = GitWorkspaceTools.previewStagedPatch(
                baseline, working, hunks, Collections.singleton(1), "Main.java");
        assertTrue(preview.contains("-line 17"));
        assertTrue(preview.contains("+line 17 B"));
        assertFalse(preview.contains("+line 1 A"));
    }

    @Test
    public void handlesInsertionAndDeletionHunksInPartialStaging() {
        String baseline = "a\nb\nc\nd\ne\nf\ng\nh\ni\nj\nk\nl\nm\nn\no\np\n";
        String working = "a\nb_inserted\nb\nc\nd\ne\nf\ng\nh\ni\nj\nk\nl\nm\no\np\n";
        List<GitWorkspaceTools.PatchHunk> hunks = GitWorkspaceTools.splitPatchHunks(
                "List.txt", "changed", DiffUtil.unifiedDiff(baseline, working, "List.txt"));
        assertEquals(2, hunks.size());

        // Stage only deletion of 'n' (hunk 1), keep without 'b_inserted'
        String staged = GitWorkspaceTools.applySelectedHunks(
                baseline, working, hunks, Collections.singleton(1));
        assertFalse(staged.contains("b_inserted"));
        assertFalse(staged.contains("\nn\n"));
        assertTrue(staged.contains("\no\n"));
    }
}
