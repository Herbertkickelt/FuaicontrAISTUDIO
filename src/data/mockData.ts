import { ProjectWorkspace, AgentTask, DiffEntry, TokenStat, SkillItem, HealthCheckItem, ModelInfo } from '../types';

export const INITIAL_PROJECTS: ProjectWorkspace[] = [
  {
    id: 'proj-1',
    name: 'FullAiContr-Android',
    description: 'Android Agent Core, SubagentManager, Workspace IDE Tools & Git Data API Integration',
    gitRepo: 'Herbertkickelt/fullaicontr',
    branch: 'main',
    files: [
      {
        path: 'app/src/main/java/com/fullaicontr/AgentLoop.java',
        name: 'AgentLoop.java',
        content: `package com.fullaicontr;

public class AgentLoop {
    private final Engine engine;
    private final ToolRegistry registry;
    private int maxIterations = 15;

    public AgentLoop(Engine engine, ToolRegistry registry) {
        this.engine = engine;
        this.registry = registry;
    }

    public void run(String prompt, AgentListener listener) {
        // Core agent loop: Model <-> Tools <-> Endtext
        listener.onStart();
        int iter = 0;
        while (iter < maxIterations) {
            String response = engine.chat(prompt);
            if (registry.hasToolCalls(response)) {
                ToolCall call = registry.parse(response);
                ToolResult result = registry.execute(call);
                prompt = result.formatForModel();
            } else {
                listener.onFinish(response);
                break;
            }
            iter++;
        }
    }
}`,
        language: 'java',
        updatedAt: '2027-01-01 09:30',
        size: 1040
      },
      {
        path: 'app/src/main/java/com/fullaicontr/Workspace.java',
        name: 'Workspace.java',
        content: `package com.fullaicontr;

import java.io.File;

public class Workspace {
    private final File rootDir;

    public Workspace(File rootDir) {
        this.rootDir = rootDir;
    }

    public File resolve(String relPath) {
        File file = new File(rootDir, relPath);
        if (!file.toPath().normalize().startsWith(rootDir.toPath())) {
            throw new SecurityException("Traversal protection violation: " + relPath);
        }
        return file;
    }

    public void writeFileAtomic(String relPath, String content) {
        File target = resolve(relPath);
        File temp = new File(target.getParentFile(), target.getName() + ".tmp");
        // Atomic write with temp file + rename
        // ...
    }
}`,
        language: 'java',
        updatedAt: '2027-01-01 09:15',
        size: 820
      },
      {
        path: 'docs/ROADMAP.md',
        name: 'ROADMAP.md',
        content: `# Project Roadmap\n\n- P0: Foreground-Service, Approval-Gate, Atomic-Write, ZIP Export, Context Compression\n- P1: Parallel Subagents, Streaming, Git Checkpoints, Web Fetch, Test Runner\n- P2: Multi-task Queue, Task Dashboard, Diff Central View, Token Statistics, Skills Library\n- P3: MCP Client, Plugin Hooks, REST Server, Remote Catalog`,
        language: 'markdown',
        updatedAt: '2027-01-01 08:00',
        size: 450
      }
    ],
    checkpoints: [
      {
        id: 'cp-1',
        message: 'Initial workspace setup and core agent loop implementation',
        timestamp: '2027-01-01 08:30',
        diffSummary: '+1420 lines across 12 files'
      },
      {
        id: 'cp-2',
        message: 'Added atomic write in Workspace.java and test runner tool',
        timestamp: '2027-01-01 09:15',
        diffSummary: '+124 -12 lines'
      }
    ]
  },
  {
    id: 'proj-2',
    name: 'Gemini-React-Dashboard',
    description: 'Modern AI Analytics and Multi-Route Dashboard with real-time SSE streaming',
    gitRepo: 'Herbertkickelt/gemini-react-dashboard',
    branch: 'feat/streaming',
    files: [
      {
        path: 'src/App.tsx',
        name: 'App.tsx',
        content: `export default function App() {\n  return <div className="p-8 text-white bg-slate-950">Gemini Dashboard Active</div>;\n}`,
        language: 'typescript',
        updatedAt: '2027-01-01 09:45',
        size: 110
      }
    ],
    checkpoints: [
      {
        id: 'cp-201',
        message: 'Initial React SPA boilerplate',
        timestamp: '2027-01-01 09:00',
        diffSummary: '+350 lines'
      }
    ]
  }
];

export const initialTasks: AgentTask[] = [
  {
    id: 'task-1',
    title: 'Refactor AgentLoop exception handling and add watchdog timer',
    role: 'coder',
    status: 'running',
    progress: 68,
    depth: 1,
    prompt: 'Analyze AgentLoop.java and implement robust timeout & exception recovery with atomic fallback.',
    startTime: '09:42:15',
    duration: '2m 14s'
  },
  {
    id: 'task-2',
    title: 'Explore repository for unit test coverage gaps',
    role: 'explorer',
    status: 'completed',
    progress: 100,
    depth: 2,
    prompt: 'Scan all test classes in com/fullaicontr and report uncovered edge cases.',
    startTime: '09:35:00',
    duration: '45s',
    result: 'Found 3 uncovered branch conditions in SubagentManager.java. Added test cases.'
  },
  {
    id: 'task-3',
    title: 'Security audit of Workspace file path containment',
    role: 'reviewer',
    status: 'pending',
    progress: 0,
    depth: 1,
    prompt: 'Verify resolve() prevents all directory traversal exploits including URL-encoded sequences.',
    startTime: '09:50:00'
  }
];

export const INITIAL_DIFFS: DiffEntry[] = [
  {
    id: 'diff-1',
    filePath: 'app/src/main/java/com/fullaicontr/Workspace.java',
    oldContent: `    public File resolve(String relPath) {\n        return new File(rootDir, relPath);\n    }`,
    newContent: `    public File resolve(String relPath) {\n        File file = new File(rootDir, relPath);\n        if (!file.toPath().normalize().startsWith(rootDir.toPath())) {\n            throw new SecurityException("Traversal protection violation: " + relPath);\n        }\n        return file;\n    }`,
    addedLines: 5,
    deletedLines: 1,
    timestamp: '2027-01-01 09:15'
  },
  {
    id: 'diff-2',
    filePath: 'app/src/main/java/com/fullaicontr/AgentLoop.java',
    oldContent: `    private int maxIterations = 10;`,
    newContent: `    private int maxIterations = 15;\n    private boolean watchdogEnabled = true;`,
    addedLines: 2,
    deletedLines: 1,
    timestamp: '2027-01-01 09:30'
  }
];

export const INITIAL_TOKEN_STATS: TokenStat[] = [
  { provider: 'Google AI Studio', model: 'gemini-2.5-flash', promptTokens: 142500, completionTokens: 38400, costEstimate: 0.00, timestamp: 'Today' },
  { provider: 'Anthropic', model: 'claude-3-7-sonnet', promptTokens: 85000, completionTokens: 24100, costEstimate: 0.42, timestamp: 'Today' },
  { provider: 'OpenAI', model: 'gpt-4o', promptTokens: 42000, completionTokens: 12800, costEstimate: 0.31, timestamp: 'Today' },
  { provider: 'DeepSeek', model: 'deepseek-chat', promptTokens: 210000, completionTokens: 62000, costEstimate: 0.05, timestamp: 'Today' }
];

export const INITIAL_SKILLS: SkillItem[] = [
  { id: 'skill-1', name: 'Android Java Best Practices', category: 'Android', content: 'Use Android SDK patterns, avoid memory leaks with Handler/WeakReferences, use EncryptedSharedPreferences for API keys.', enabled: true },
  { id: 'skill-2', name: 'JUnit 4 Unit Testing', category: 'Testing', content: 'Write robust unit tests with JUnit 4 and Mockito. Verify all async callbacks and exception conditions.', enabled: true },
  { id: 'skill-3', name: 'Git Data API Integration', category: 'Git', content: 'Construct single-commit pushes using Blobs -> Tree -> Commit -> Ref GraphQL/REST API endpoints.', enabled: true },
  { id: 'skill-4', name: 'Security & Secret Redaction', category: 'Security', content: 'Ensure all tokens and keys are masked as •••[secret] in tool outputs, logs, and diffs.', enabled: true }
];

export const INITIAL_HEALTH_CHECKS: HealthCheckItem[] = [
  { id: 'hc-1', name: 'API Key & Provider Credential Store', category: 'Provider', status: 'passed', message: 'EncryptedSharedPreferences active, 12 keys configured', lastChecked: '09:55:00' },
  { id: 'hc-2', name: 'Workspace Traversal Containment', category: 'Workspace', status: 'passed', message: 'Root sandbox strictly enforced, 0 violations', lastChecked: '09:55:00' },
  { id: 'hc-3', name: 'Git Remote Tree & SHA Blob Sync', category: 'Git', status: 'passed', message: 'HEAD matches remote branch main', lastChecked: '09:52:10' },
  { id: 'hc-4', name: 'JVM Test Suite (172 tests)', category: 'Tests', status: 'passed', message: '172/172 tests passed successfully in CI', lastChecked: '09:40:00' },
  { id: 'hc-5', name: 'IP Rotation & Tor/Orbot Proxy', category: 'IP Rotation', status: 'warning', message: 'Tor proxy 127.0.0.1:9050 fallback standby (Direct route active)', lastChecked: '09:55:00' }
];

export const INITIAL_MODELS: ModelInfo[] = [
  { id: 'm-1', name: 'Gemini 2.5 Flash', provider: 'Google AI Studio', contextWindow: 1048576, supportsVision: true, supportsTools: true, freeTier: true, speed: 'Fast' },
  { id: 'm-2', name: 'Gemini 2.5 Pro', provider: 'Google AI Studio', contextWindow: 2097152, supportsVision: true, supportsTools: true, freeTier: true, speed: 'Deep Reasoning' },
  { id: 'm-3', name: 'Claude 3.7 Sonnet', provider: 'Anthropic', contextWindow: 200000, supportsVision: true, supportsTools: true, freeTier: false, speed: 'Deep Reasoning' },
  { id: 'm-4', name: 'GPT-4o', provider: 'OpenAI', contextWindow: 128000, supportsVision: true, supportsTools: true, freeTier: false, speed: 'Balanced' },
  { id: 'm-5', name: 'DeepSeek V3', provider: 'DeepSeek', contextWindow: 64000, supportsVision: false, supportsTools: true, freeTier: true, speed: 'Fast' },
  { id: 'm-6', name: 'Llama 3.3 70B', provider: 'Groq / HF', contextWindow: 128000, supportsVision: false, supportsTools: true, freeTier: true, speed: 'Fast' }
];
