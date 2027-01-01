package com.fullaicontr;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GitThreeWayMergeTest {

    @Test
    public void autoMergesDisjointLocalAndRemoteEditsWithoutConflicts() {
        String base = "line1\nline2\nline3\nline4\nline5\n";
        String local = "line1 LOCAL\nline2\nline3\nline4\nline5\n";
        String remote = "line1\nline2\nline3\nline4\nline5 REMOTE\n";

        GitWorkspaceTools.ThreeWayMergeResult result =
                GitWorkspaceTools.threeWayMerge(base, local, remote, "HEAD", "origin/main");

        assertFalse(result.hasConflicts());
        assertEquals(0, result.conflictCount);
        assertEquals("line1 LOCAL\nline2\nline3\nline4\nline5 REMOTE\n", result.mergedContent);
    }

    @Test
    public void mergesIdenticalChangesCleanly() {
        String base = "a\nb\nc\n";
        String same = "a\nB\nc\n";
        GitWorkspaceTools.ThreeWayMergeResult result =
                GitWorkspaceTools.threeWayMerge(base, same, same, "LOCAL", "REMOTE");
        assertFalse(result.hasConflicts());
        assertEquals(same, result.mergedContent);
    }

    @Test
    public void emitsStandardConflictMarkersAndResolvesPerConflictIndex() {
        String base = "top\nmid1\nmid2\nend\n";
        String local = "top\nlocalA\nmid2\nend\n";
        String remote = "top\nremoteB\nmid2\nend\n";

        GitWorkspaceTools.ThreeWayMergeResult result =
                GitWorkspaceTools.threeWayMerge(base, local, remote, "HEAD", "incoming");
        assertTrue(result.hasConflicts());
        assertEquals(1, result.conflictCount);
        assertTrue(result.mergedContent.contains("<<<<<<< HEAD"));
        assertTrue(result.mergedContent.contains("localA"));
        assertTrue(result.mergedContent.contains("======="));
        assertTrue(result.mergedContent.contains("remoteB"));
        assertTrue(result.mergedContent.contains(">>>>>>> incoming"));

        assertEquals("top\nlocalA\nmid2\nend\n",
                GitWorkspaceTools.resolveConflictAt(result.mergedContent, 0,
                        GitWorkspaceTools.ConflictChoice.KEEP_LOCAL));
        assertEquals("top\nremoteB\nmid2\nend\n",
                GitWorkspaceTools.resolveConflictAt(result.mergedContent, 0,
                        GitWorkspaceTools.ConflictChoice.KEEP_REMOTE));
        assertEquals("top\nlocalA\nremoteB\nmid2\nend\n",
                GitWorkspaceTools.resolveConflictAt(result.mergedContent, 0,
                        GitWorkspaceTools.ConflictChoice.KEEP_BOTH));
    }

    @Test
    public void mergesTrailingAdditionsAndResolvesSecondConflictIndependently() {
        String base = "start\n";
        String local = "start\nlocalTail\n";
        String remote = "start\nremoteTail\n";
        GitWorkspaceTools.ThreeWayMergeResult tailConflict =
                GitWorkspaceTools.threeWayMerge(base, local, remote, "HEAD", "REMOTE");
        assertTrue(tailConflict.hasConflicts());
        assertEquals(1, tailConflict.conflictCount);
        assertTrue(tailConflict.mergedContent.contains("localTail"));
        assertTrue(tailConflict.mergedContent.contains("remoteTail"));

        String twoConflicts = "<<<<<<< A\n1\n=======\n2\n>>>>>>> B\nmid\n<<<<<<< A\n3\n=======\n4\n>>>>>>> B\n";
        String onlySecondResolved = GitWorkspaceTools.resolveConflictAt(
                twoConflicts, 1, GitWorkspaceTools.ConflictChoice.KEEP_REMOTE);
        assertTrue(onlySecondResolved.contains("<<<<<<< A"));
        assertTrue(onlySecondResolved.contains("mid\n4\n"));
        assertFalse(onlySecondResolved.contains("\n3\n"));
    }
}
