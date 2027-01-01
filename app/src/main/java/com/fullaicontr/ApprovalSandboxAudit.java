package com.fullaicontr;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Risk-tier classification, sandbox boundary checks, and bounded secret-redacted audit trail
 * for agent tool executions (g16-approval-sandbox-audit). Pure Java 8 + org.json, JVM-testable.
 */
public final class ApprovalSandboxAudit {
    public static final int MAX_ENTRIES = 200;
    private static final int MAX_SUMMARY_CHARS = 160;
    private static final String PREF_KEY = "tool_audit_log";
    private static final Object LOCK = new Object();
    private static final List<AuditEntry> MEMORY = new ArrayList<>();
    private static boolean hydratedFromPrefs = false;

    public enum RiskLevel {
        READ_ONLY("Niedrig · Lesend"),
        WORKSPACE_WRITE("Mittel · Schreibend"),
        EXECUTION("Hoch · Ausführung"),
        EXTERNAL("Kritisch · Extern");

        public final String label;

        RiskLevel(String label) {
            this.label = label;
        }
    }

    public enum Decision {
        APPROVED("Freigegeben"),
        DENIED("Abgelehnt"),
        AUTO_APPROVED("Auto-Freigabe"),
        BLOCKED_SANDBOX("Sandbox blockiert");

        public final String label;

        Decision(String label) {
            this.label = label;
        }
    }

    public static final class PolicyDecision {
        public final boolean allowed;
        public final boolean requiresApproval;
        public final RiskLevel riskLevel;
        public final String blockReason;

        PolicyDecision(boolean allowed, boolean requiresApproval, RiskLevel riskLevel, String blockReason) {
            this.allowed = allowed;
            this.requiresApproval = requiresApproval;
            this.riskLevel = riskLevel;
            this.blockReason = blockReason == null ? "" : blockReason;
        }
    }

    public static final class AuditEntry {
        public final long timestampMs;
        public final String toolName;
        public final RiskLevel riskLevel;
        public final Decision decision;
        public final String summary;
        public final String reason;

        AuditEntry(long timestampMs, String toolName, RiskLevel riskLevel,
                   Decision decision, String summary, String reason) {
            this.timestampMs = timestampMs;
            this.toolName = toolName;
            this.riskLevel = riskLevel;
            this.decision = decision;
            this.summary = summary == null ? "" : summary;
            this.reason = reason == null ? "" : reason;
        }
    }

    private ApprovalSandboxAudit() { }

    public static boolean isKnownBuiltIn(String toolName) {
        if (toolName == null) return false;
        switch (toolName) {
            case "list_files":
            case "read_file":
            case "search_files":
            case "get_workspace_tree":
            case "get_repo_map":
            case "checkpoint_save":
            case "write_file":
            case "edit_file":
            case "delete_file":
            case "checkpoint_restore":
            case "task":
            case "run_command":
            case "run_tests":
            case "web_fetch":
            case "github_push":
                return true;
            default:
                return false;
        }
    }

    public static RiskLevel classifyRisk(String toolName, boolean isCustomTool) {
        if (isCustomTool) return RiskLevel.EXECUTION;
        if (toolName == null) return RiskLevel.EXECUTION;
        switch (toolName) {
            case "list_files":
            case "read_file":
            case "search_files":
            case "get_workspace_tree":
            case "get_repo_map":
            case "checkpoint_save":
                return RiskLevel.READ_ONLY;
            case "write_file":
            case "edit_file":
            case "delete_file":
            case "checkpoint_restore":
            case "task":
                return RiskLevel.WORKSPACE_WRITE;
            case "run_command":
            case "run_tests":
                return RiskLevel.EXECUTION;
            case "web_fetch":
            case "github_push":
                return RiskLevel.EXTERNAL;
            default:
                return RiskLevel.EXECUTION;
        }
    }

    public static PolicyDecision evaluate(String toolName, JSONObject args,
                                          boolean isCustomTool, boolean gated) {
        RiskLevel risk = classifyRisk(toolName, isCustomTool);
        if (toolName == null || toolName.trim().isEmpty()) {
            return new PolicyDecision(false, false, risk, "Unbekanntes Tool");
        }
        if ("write_file".equals(toolName) || "edit_file".equals(toolName) || "delete_file".equals(toolName)) {
            String path = args == null ? "" : args.optString("path", "").trim();
            if (isUnsafeWorkspacePath(path)) {
                return new PolicyDecision(false, false, risk,
                        "Sandbox-Schutz: Pfad außerhalb oder geschützter Git-Bereich (" + path + ")");
            }
        }
        if ("web_fetch".equals(toolName)) {
            String url = args == null ? "" : args.optString("url", "").trim().toLowerCase(Locale.ROOT);
            if (!url.isEmpty() && !(url.startsWith("http://") || url.startsWith("https://"))) {
                return new PolicyDecision(false, false, risk,
                        "Sandbox-Schutz: Nur http/https (http:// und https://) sind in web_fetch erlaubt");
            }
        }
        boolean needsApproval = gated || isCustomTool || risk != RiskLevel.READ_ONLY;
        return new PolicyDecision(true, needsApproval, risk, "");
    }

    static boolean isUnsafeWorkspacePath(String rawPath) {
        if (rawPath == null || rawPath.isEmpty()) return false;
        String normalized = rawPath.replace('\\', '/').trim();
        if (normalized.startsWith("/") || normalized.startsWith("~")) return true;
        String[] segments = normalized.split("/");
        for (int i = 0; i < segments.length; i++) {
            String seg = segments[i].trim();
            if ("..".equals(seg)) return true;
            if (i == 0 && ".git".equals(seg)) return true;
        }
        return false;
    }

    public static void record(Prefs prefs, String toolName, RiskLevel riskLevel,
                              Decision decision, String summary, String reason) {
        String safeTool = toolName == null ? "unknown" : toolName;
        RiskLevel safeRisk = riskLevel == null ? RiskLevel.EXECUTION : riskLevel;
        Decision safeDecision = decision == null ? Decision.DENIED : decision;
        String safeSummary = sanitizeText(summary, prefs);
        String safeReason = sanitizeText(reason, prefs);
        AuditEntry entry = new AuditEntry(System.currentTimeMillis(), safeTool, safeRisk,
                safeDecision, safeSummary, safeReason);
        synchronized (LOCK) {
            if (!hydratedFromPrefs && prefs != null) {
                List<AuditEntry> existing = loadFromPrefs(prefs);
                if (!existing.isEmpty()) {
                    MEMORY.addAll(0, existing);
                }
                hydratedFromPrefs = true;
            }
            MEMORY.add(entry);
            while (MEMORY.size() > MAX_ENTRIES) {
                MEMORY.remove(0);
            }
            if (prefs != null) {
                persistEntriesLocked(prefs);
            }
        }
    }

    public static List<AuditEntry> recentEntries() {
        synchronized (LOCK) {
            return Collections.unmodifiableList(new ArrayList<>(MEMORY));
        }
    }

    public static List<String> readFormatted(Prefs prefs) {
        List<AuditEntry> source;
        if (prefs != null) {
            source = loadFromPrefs(prefs);
            if (source.isEmpty()) {
                synchronized (LOCK) {
                    source = new ArrayList<>(MEMORY);
                }
            }
        } else {
            synchronized (LOCK) {
                source = new ArrayList<>(MEMORY);
            }
        }
        List<String> formatted = new ArrayList<>(source.size());
        for (int i = source.size() - 1; i >= 0; i--) {
            formatted.add(formatLine(source.get(i)));
        }
        return formatted;
    }

    public static void clear(Prefs prefs) {
        synchronized (LOCK) {
            MEMORY.clear();
            hydratedFromPrefs = false;
            if (prefs != null) {
                prefs.setRawPref(PREF_KEY, "[]");
            }
        }
    }

    public static String formatLine(AuditEntry entry) {
        if (entry == null) return "";
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
        StringBuilder out = new StringBuilder();
        out.append(fmt.format(new Date(entry.timestampMs)))
                .append("  ·  [")
                .append(entry.riskLevel.label)
                .append("] ")
                .append(entry.toolName)
                .append(" → ")
                .append(entry.decision.label);
        if (!entry.summary.isEmpty()) {
            out.append(" (").append(entry.summary).append(')');
        }
        if (!entry.reason.isEmpty()) {
            out.append(" — ").append(entry.reason);
        }
        return out.toString();
    }

    private static String sanitizeText(String value, Prefs prefs) {
        if (value == null) return "";
        String cleaned = value.replace('\n', ' ').replace('\r', ' ').trim();
        if (prefs != null) {
            cleaned = SecretRedactor.redact(cleaned, SecretRedactor.secrets(prefs));
        }
        if (cleaned.length() > MAX_SUMMARY_CHARS) {
            return cleaned.substring(0, MAX_SUMMARY_CHARS) + "…";
        }
        return cleaned;
    }

    private static void persistEntriesLocked(Prefs prefs) {
        try {
            List<AuditEntry> merged = loadFromPrefs(prefs);
            // Sync MEMORY into merged capped at MAX_ENTRIES (prefer MEMORY when non-empty)
            List<AuditEntry> target = MEMORY.isEmpty() ? merged : MEMORY;
            int start = Math.max(0, target.size() - MAX_ENTRIES);
            JSONArray array = new JSONArray();
            for (int i = start; i < target.size(); i++) {
                AuditEntry e = target.get(i);
                JSONObject obj = new JSONObject();
                obj.put("ts", e.timestampMs);
                obj.put("tool", e.toolName);
                obj.put("risk", e.riskLevel.name());
                obj.put("decision", e.decision.name());
                obj.put("summary", e.summary);
                obj.put("reason", e.reason);
                array.put(obj);
            }
            prefs.setRawPref(PREF_KEY, array.toString());
        } catch (JSONException ignored) { }
    }

    private static List<AuditEntry> loadFromPrefs(Prefs prefs) {
        List<AuditEntry> out = new ArrayList<>();
        if (prefs == null) return out;
        String raw = prefs.getRawPref(PREF_KEY);
        if (raw == null || raw.trim().isEmpty()) return out;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                long ts = obj.optLong("ts", 0L);
                String tool = obj.optString("tool", "unknown");
                RiskLevel risk = parseRisk(obj.optString("risk", ""));
                Decision dec = parseDecision(obj.optString("decision", ""));
                String summary = obj.optString("summary", "");
                String reason = obj.optString("reason", "");
                out.add(new AuditEntry(ts, tool, risk, dec, summary, reason));
            }
        } catch (JSONException ignored) { }
        return out;
    }

    private static RiskLevel parseRisk(String raw) {
        try { return RiskLevel.valueOf(raw); }
        catch (Exception e) { return RiskLevel.EXECUTION; }
    }

    private static Decision parseDecision(String raw) {
        try { return Decision.valueOf(raw); }
        catch (Exception e) { return Decision.DENIED; }
    }
}
