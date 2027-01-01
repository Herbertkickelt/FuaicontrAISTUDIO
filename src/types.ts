export type ViewMode = 'dashboard' | 'workspace' | 'tasks' | 'diffs' | 'stats' | 'skills' | 'health' | 'models';

export interface ProjectFile {
  path: string;
  name: string;
  content: string;
  language: string;
  updatedAt: string;
  size: number;
}

export interface ProjectWorkspace {
  id: string;
  name: string;
  description: string;
  gitRepo?: string;
  branch: string;
  files: ProjectFile[];
  checkpoints: {
    id: string;
    message: string;
    timestamp: string;
    diffSummary: string;
  }[];
}

export interface AgentTask {
  id: string;
  title: string;
  role: 'coder' | 'explorer' | 'reviewer' | 'planner';
  status: 'pending' | 'running' | 'completed' | 'failed';
  progress: number;
  depth: number;
  prompt: string;
  result?: string;
  startTime: string;
  duration?: string;
}

export interface DiffEntry {
  id: string;
  filePath: string;
  oldContent: string;
  newContent: string;
  addedLines: number;
  deletedLines: number;
  timestamp: string;
}

export interface TokenStat {
  provider: string;
  model: string;
  promptTokens: number;
  completionTokens: number;
  costEstimate: number;
  timestamp: string;
}

export interface SkillItem {
  id: string;
  name: string;
  category: string;
  content: string;
  enabled: boolean;
}

export interface HealthCheckItem {
  id: string;
  name: string;
  category: 'Provider' | 'Workspace' | 'Git' | 'Tests' | 'IP Rotation';
  status: 'passed' | 'warning' | 'failed' | 'running';
  message: string;
  lastChecked: string;
}

export interface ModelInfo {
  id: string;
  name: string;
  provider: string;
  contextWindow: number;
  supportsVision: boolean;
  supportsTools: boolean;
  freeTier: boolean;
  speed: 'Fast' | 'Balanced' | 'Deep Reasoning';
}
