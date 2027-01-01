package com.fullaicontr;

import com.fullaicontr.tools.CustomTool;
import com.fullaicontr.tools.ToolCall;
import com.fullaicontr.tools.ToolRegistry;
import com.fullaicontr.tools.ToolResult;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ApprovalSandboxAuditTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Workspace ws;

    @Before
    public void setUp() throws Exception {
        ToolRegistry.APPROVAL = null;
        ToolRegistry.setCustomTools(Collections.<CustomTool>emptyList());
        ApprovalSandboxAudit.clear(null);
        ws = new Workspace(tmp.getRoot());
    }

    @After
    public void tearDown() {
        ToolRegistry.APPROVAL = null;
        ToolRegistry.setCustomTools(Collections.<CustomTool>emptyList());
        ApprovalSandboxAudit.clear(null);
    }

    @Test
    public void classifiesToolRiskLevelsAccurately() {
        assertEquals(ApprovalSandboxAudit.RiskLevel.READ_ONLY,
                ApprovalSandboxAudit.classifyRisk("read_file", false));
        assertEquals(ApprovalSandboxAudit.RiskLevel.WORKSPACE_WRITE,
                ApprovalSandboxAudit.classifyRisk("write_file", false));
        assertEquals(ApprovalSandboxAudit.RiskLevel.EXECUTION,
                ApprovalSandboxAudit.classifyRisk("run_command", false));
        assertEquals(ApprovalSandboxAudit.RiskLevel.EXTERNAL,
                ApprovalSandboxAudit.classifyRisk("github_push", false));
        assertEquals(ApprovalSandboxAudit.RiskLevel.EXECUTION,
                ApprovalSandboxAudit.classifyRisk("custom_lint", true));
    }

    @Test
    public void sandboxBlocksTraversalGitInternalPathsAndUnsafeWebFetchSchemes() throws Exception {
        ToolResult dotDot = ToolRegistry.execute(
                new ToolCall("c1", "write_file",
                        new JSONObject().put("path", "../escape.txt").put("content", "x").toString()),
                ws, null, null, null, null);
        assertFalse(dotDot.success);
        assertTrue(dotDot.output.contains("Sandbox-Schutz"));

        ToolResult gitConfig = ToolRegistry.execute(
                new ToolCall("c2", "write_file",
                        new JSONObject().put("path", ".git/config").put("content", "x").toString()),
                ws, null, null, null, null);
        assertFalse(gitConfig.success);
        assertTrue(gitConfig.output.contains("Sandbox-Schutz"));

        ToolResult fileScheme = ToolRegistry.execute(
                new ToolCall("c3", "web_fetch",
                        new JSONObject().put("url", "file:///etc/passwd").toString()),
                ws, null, null, null, null);
        assertFalse(fileScheme.success);
        assertTrue(fileScheme.output.contains("Sandbox-Schutz"));

        List<ApprovalSandboxAudit.AuditEntry> entries = ApprovalSandboxAudit.recentEntries();
        assertEquals(3, entries.size());
        for (ApprovalSandboxAudit.AuditEntry entry : entries) {
            assertEquals(ApprovalSandboxAudit.Decision.BLOCKED_SANDBOX, entry.decision);
        }
    }

    @Test
    public void recordsApprovedDeniedAndAutoApprovedDecisionsInBoundedLog() throws Exception {
        ToolRegistry.APPROVAL = (tool, summary) -> false;
        ToolResult denied = ToolRegistry.execute(
                new ToolCall("c1", "write_file",
                        new JSONObject().put("path", "a.txt").put("content", "hello").toString()),
                ws, null, null, null, null);
        assertFalse(denied.success);

        ToolRegistry.APPROVAL = (tool, summary) -> true;
        ToolResult approved = ToolRegistry.execute(
                new ToolCall("c2", "write_file",
                        new JSONObject().put("path", "a.txt").put("content", "hello").toString()),
                ws, null, null, null, null);
        assertTrue(approved.success);

        ToolRegistry.APPROVAL = null;
        ToolResult autoApproved = ToolRegistry.execute(
                new ToolCall("c3", "delete_file",
                        new JSONObject().put("path", "a.txt").toString()),
                ws, null, null, null, null);
        assertTrue(autoApproved.success);

        List<ApprovalSandboxAudit.AuditEntry> entries = ApprovalSandboxAudit.recentEntries();
        assertEquals(3, entries.size());
        assertEquals(ApprovalSandboxAudit.Decision.DENIED, entries.get(0).decision);
        assertEquals(ApprovalSandboxAudit.Decision.APPROVED, entries.get(1).decision);
        assertEquals(ApprovalSandboxAudit.Decision.AUTO_APPROVED, entries.get(2).decision);

        List<String> formatted = ApprovalSandboxAudit.readFormatted(null);
        assertEquals(3, formatted.size());
        assertTrue(formatted.get(0).contains("delete_file"));
        assertTrue(formatted.get(0).contains("Auto-Freigabe"));
    }

    @Test
    public void auditRingEnforcesMaximumEntryBound() {
        for (int i = 0; i < ApprovalSandboxAudit.MAX_ENTRIES + 25; i++) {
            ApprovalSandboxAudit.record(null, "write_file",
                    ApprovalSandboxAudit.RiskLevel.WORKSPACE_WRITE,
                    ApprovalSandboxAudit.Decision.APPROVED, "path=f" + i + ".txt", "");
        }
        List<ApprovalSandboxAudit.AuditEntry> entries = ApprovalSandboxAudit.recentEntries();
        assertEquals(ApprovalSandboxAudit.MAX_ENTRIES, entries.size());
        assertTrue(entries.get(0).summary.contains("f25.txt"));
    }
}
