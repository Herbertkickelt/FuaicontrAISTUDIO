# Web-Frontend-Architekturplan für FullAiContr (Nur Planung – keine Umsetzung vorerst)

## 1. Ausgangslage & Zielbild
FullAiContr ist aktuell eine native Android-App in Java 8 (`com.fullaicontr`), deren Kernlogik (`AgentLoop`, `SubagentManager`, `ToolRegistry`, `Workspace`, `WorkspaceIdeTools`, `GitWorkspaceTools`, `ApprovalSandboxAudit`, `ApiClient`, `ModelCatalog`, `RoadmapCatalog`) bereits sauber von Android-UI-Klassen entkoppelt ist.

Ziel eines künftigen Web-Frontends ist **kein** isolierter UI-Nachbau mit Mock-Daten, sondern eine browserbasierte Oberfläche (Desktop/Tablet/LAN), die direkt an den realen Kern von FullAiContr angebunden wird – wahlweise über:
- **Modus A (Lokaler Companion-Server auf Android / Termux / PC):** Ein schlanker eingebetteter HTTP/SSE/WebSocket-Bridge-Server (`com.fullaicontr.bridge` / Node- oder Java-Server), gebunden an `127.0.0.1` oder per Token abgesichertes LAN/TLS, der direkt mit `Workspace`, `AgentLoop`, `ToolRegistry` und `GitWorkspaceTools` arbeitet.
- **Modus B (Standalone-Web-Backend + Shared Core):** Auslagerung der reinen Java-Kernmodule (`core` Gradle-Modul ohne `android.*`-Imports) hinter einen Express-/Java-API-Server.

## 2. Notwendige Architektur-Vorbereitung im Android-Repo (Vorstufe)
1. **Gradle-Modultrennung (`:core` vs. `:app`):**
   - Reine Java-Klassen (`AgentLoop`, `SubagentManager`, `Workspace`, `DiffUtil`, `GitWorkspaceTools`, `WorkspaceIdeTools`, `ModelCatalog`, `RoadmapCatalog`, `SecretRedactor`, `ApprovalSandboxAudit` In-Memory-Kern) in ein reines JVM-Modul `:core` ohne Android-SDK-Abhängigkeiten verschieben.
   - Android-spezifische Adapter (`Prefs` mit `EncryptedSharedPreferences`, `AgentForegroundService`, Activities) verbleiben in `:app`.
2. **Einheitliches Event- & Transport-Contract (`BridgeProtocol`):**
   - Definition JSON-serialisierbarer DTOs für:
     - `AgentEvent` (Streaming-Deltas, Tool-Start/Result, Subagent-Depth, Approval-Anfrage, Laufstatus `AgentRunState`).
     - `ApprovalRequest` / `ApprovalResponse` (mit `RiskLevel`, `Decision`, Timeout-Fallback = Ablehnung).
     - `WorkspaceSnapshot` (Dateibaum, Datei-Read/Write mit atomarem Save, `PatchHunk`-Liste und `applySelectedHunks`).

## 3. Geplante API- & Streaming-Schnittstellen (Contract)
- `GET /api/projects` & `POST /api/projects/active` → `Workspace`-Projekte, `Self-Mirror`-Flag
- `GET /api/files/tree` / `GET /api/files?path=...` / `PUT /api/files` → `Workspace.resolve()` + atomares Schreiben + `SecretRedactor`
- `GET /api/git/hunks` & `POST /api/git/stage-hunks` → `GitWorkspaceTools.filePatchHunks()` + `applySelectedHunks()`
- `POST /api/agent/run` & `GET /api/agent/stream` (SSE) → `AgentLoop` + `SubagentManager`
- `POST /api/agent/approve` → Asynchrone Bestätigung für `ApprovalHandler` + `ApprovalSandboxAudit`
- `GET /api/models` / `GET /api/stats` / `GET /api/roadmap` / `GET /api/audit` → `ModelCatalog`, `StatsPanel`, `RoadmapCatalog`, `ApprovalSandboxAudit`

## 4. Sicherheits- & Datenschutz-Leitplanken für das Web-Frontend
1. **Keine API-Keys im Browser:** Sämtliche Provider-Keys und GitHub-PATs bleiben ausschließlich im Server/Android-Keystore (`EncryptedSharedPreferences` / `process.env`); `SecretRedactor` maskiert alle Outputs vor Auslieferung ans Web-Frontend.
2. **Loopback / Auth-Token Pflicht:** Bindung standardmäßig nur auf `127.0.0.1`; LAN-Zugriff nur über TLS + zeitlich begrenztes Pairing-Token.
3. **Approval-Gate & Sandbox auch im Browser erzwingen:** Keine direkte Dateisystem- oder Shell-Ausführung aus dem Client; jede `WORKSPACE_WRITE`-, `EXECUTION`- und `EXTERNAL`-Aktion durchläuft `ApprovalSandboxAudit.evaluate(...)` und erfordert explizite Nutzerfreigabe.

## 5. Geplante Frontend-Modulgrenzen (React + TypeScript, später)
- **Layout-Shell:** Projekt-/Branch-Switcher, Verbindungsstatus zum Bridge-Server, Not-Stopp für laufende Agenten.
- **Chat & Agent-Timeline:** SSE-Markdown-Stream, einklappbare Tool-Karten, Subagent-Baum (`DEPTH`), interaktive Approval-Modals mit Risiko-Badge (`ApprovalSandboxAudit.RiskLevel`).
- **Workbench & Diff/Hunk-Review:** Dateibaum, Multi-Tab-Editor (CodeMirror/Monaco), `@@`-Hunk-Checkboxen für partielles Staging (`g07`), Conflict-Resolver.
- **Diagnostics & Konfiguration:** ModelCatalog-Route-Status, Token-/Budget-Zähler, Audit-Log-Ansicht (`g16`), Roadmap-Übersicht (`RoadmapCatalog`).

## 6. Schrittweise Umsetzungsphasen (erst nach Freigabe)
- **Phase 1:** Gradle-Split `:core` + JSON-DTOs + lokaler Bridge-Endpunkt (nur Loopback).
- **Phase 2:** Read-Only Web-Inspector (Projekte, Dateibaum, Diffs/Hunks, Roadmap, Audit-Log).
- **Phase 3:** Interaktiver Agent-Stream (SSE) + Approval-Dialoge im Browser.
- **Phase 4:** Multi-Tab-Editor, partielles Hunk-Staging und GitHub-Push-Workflow.
