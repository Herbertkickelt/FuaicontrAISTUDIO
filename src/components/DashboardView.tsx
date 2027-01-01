import React, { useState } from 'react';
import { ProjectWorkspace, AgentTask } from '../types';
import { 
  Sparkles, 
  Play, 
  CheckCircle2, 
  Clock, 
  GitBranch, 
  Cpu, 
  Shield, 
  Zap, 
  FileCode, 
  ArrowRight,
  RefreshCw,
  Server,
  FolderGit2
} from 'lucide-react';

interface DashboardViewProps {
  projects: ProjectWorkspace[];
  tasks: AgentTask[];
  onNavigate: (view: any) => void;
}

export const DashboardView: React.FC<DashboardViewProps> = ({ projects, tasks, onNavigate }) => {
  const [promptInput, setPromptInput] = useState('');
  const [isRunning, setIsRunning] = useState(false);
  const [activeRoute, setActiveRoute] = useState('Google AI Studio (Gemini 2.5 Flash)');

  const handleRunAgent = (e: React.FormEvent) => {
    e.preventDefault();
    if (!promptInput.trim()) return;
    setIsRunning(true);
    setTimeout(() => {
      setIsRunning(false);
      setPromptInput('');
      onNavigate('tasks');
    }, 1200);
  };

  const activeProject = projects[0];

  return (
    <div className="p-8 space-y-8 max-w-7xl mx-auto">
      {/* Top Banner */}
      <div className="relative overflow-hidden rounded-3xl bg-gradient-to-r from-indigo-900/60 via-slate-900 to-violet-950/60 border border-slate-800/80 p-8 shadow-2xl">
        <div className="absolute top-0 right-0 -mt-12 -mr-12 w-96 h-96 bg-indigo-500/10 rounded-full blur-3xl pointer-events-none"></div>
        <div className="relative z-10 flex flex-col md:flex-row items-start md:items-center justify-between gap-6">
          <div className="space-y-3">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-indigo-500/20 border border-indigo-500/30 text-indigo-300 text-xs font-medium">
              <Sparkles className="w-3.5 h-3.5" />
              <span>FullAiContr Android Agent Suite & Control Center</span>
            </div>
            <h1 className="text-3xl font-extrabold text-white tracking-tight">
              Autonomous AI Code Generation & Multi-Route Workspace
            </h1>
            <p className="text-slate-400 text-sm max-w-2xl leading-relaxed">
              Equipped with Subagent Manager (4 roles), Workspace atomic file operations, LCS Unified Diffs, Encrypted SharedPreferences, and 172 JVM Unit Tests.
            </p>
          </div>
          <div className="flex items-center gap-3">
            <button 
              onClick={() => onNavigate('tasks')}
              className="px-5 py-3 rounded-xl bg-gradient-to-r from-indigo-600 to-violet-600 text-white font-semibold text-sm shadow-lg shadow-indigo-600/30 hover:shadow-indigo-600/50 hover:scale-[1.02] transition-all flex items-center gap-2"
            >
              <Play className="w-4 h-4 fill-white" />
              <span>View Task Queue</span>
            </button>
            <button 
              onClick={() => onNavigate('workspace')}
              className="px-5 py-3 rounded-xl bg-slate-800/80 hover:bg-slate-700/80 text-slate-200 font-semibold text-sm border border-slate-700/60 transition-all flex items-center gap-2"
            >
              <FileCode className="w-4 h-4 text-indigo-400" />
              <span>Workspace IDE</span>
            </button>
          </div>
        </div>
      </div>

      {/* Stats Grid */}
      <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
        <div className="bg-slate-900/80 border border-slate-800/80 rounded-2xl p-6 relative overflow-hidden group hover:border-slate-700 transition-all">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-400">Active Workspace</span>
            <div className="p-2 rounded-xl bg-indigo-500/10 text-indigo-400">
              <FolderGit2 className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h3 className="text-lg font-bold text-white">{activeProject.name}</h3>
            <p className="text-xs text-slate-400 mt-1 flex items-center gap-1 font-mono">
              <GitBranch className="w-3.5 h-3.5 text-indigo-400" />
              {activeProject.branch} • {activeProject.files.length} Files
            </p>
          </div>
        </div>

        <div className="bg-slate-900/80 border border-slate-800/80 rounded-2xl p-6 relative overflow-hidden group hover:border-slate-700 transition-all">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-400">Active Subagents</span>
            <div className="p-2 rounded-xl bg-amber-500/10 text-amber-400">
              <Clock className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h3 className="text-lg font-bold text-white">{tasks.filter(t => t.status === 'running').length} Running</h3>
            <p className="text-xs text-slate-400 mt-1 flex items-center gap-1">
              <span className="text-amber-400 font-semibold">Coder, Explorer</span> • Depth 2 max
            </p>
          </div>
        </div>

        <div className="bg-slate-900/80 border border-slate-800/80 rounded-2xl p-6 relative overflow-hidden group hover:border-slate-700 transition-all">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-400">Test Suite (CI)</span>
            <div className="p-2 rounded-xl bg-emerald-500/10 text-emerald-400">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h3 className="text-lg font-bold text-white">172 / 172 Passed</h3>
            <p className="text-xs text-emerald-400 mt-1 font-medium">JUnit 4 + org.json verified</p>
          </div>
        </div>

        <div className="bg-slate-900/80 border border-slate-800/80 rounded-2xl p-6 relative overflow-hidden group hover:border-slate-700 transition-all">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-400">Multi-Route Engine</span>
            <div className="p-2 rounded-xl bg-cyan-500/10 text-cyan-400">
              <Server className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h3 className="text-lg font-bold text-white">39 Providers</h3>
            <p className="text-xs text-slate-400 mt-1 font-mono">142 Models • IP Rotation Ready</p>
          </div>
        </div>
      </div>

      {/* Agent Prompt Runner */}
      <div className="bg-slate-900/90 border border-slate-800 rounded-3xl p-8 shadow-xl">
        <div className="flex items-center justify-between mb-6">
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded-lg bg-indigo-600/20 text-indigo-400 flex items-center justify-center">
              <Zap className="w-4 h-4" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-white">Quick Agent Prompt Dispatcher</h2>
              <p className="text-xs text-slate-400">Send tasks directly to the agent loop with automated tool execution</p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <span className="text-xs text-slate-400">Active Route:</span>
            <select 
              value={activeRoute}
              onChange={(e) => setActiveRoute(e.target.value)}
              className="bg-slate-950 border border-slate-800 rounded-xl px-3 py-1.5 text-xs text-slate-200 font-medium focus:outline-none focus:ring-2 focus:ring-indigo-500"
            >
              <option>Google AI Studio (Gemini 2.5 Flash)</option>
              <option>Anthropic (Claude 3.7 Sonnet)</option>
              <option>OpenAI (GPT-4o)</option>
              <option>DeepSeek (V3 Free Route)</option>
            </select>
          </div>
        </div>

        <form onSubmit={handleRunAgent} className="space-y-4">
          <div className="relative">
            <textarea
              rows={3}
              value={promptInput}
              onChange={(e) => setPromptInput(e.target.value)}
              placeholder="Describe the coding task, refactoring request, or bug fix for the agent loop..."
              className="w-full rounded-2xl bg-slate-950 border border-slate-800/80 p-4 text-sm text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 resize-none font-mono"
            />
            <div className="absolute bottom-3 right-3 flex items-center gap-2">
              <span className="text-[11px] text-slate-500 font-mono">Tools: list, read, write, edit, search, run_tests</span>
              <button
                type="submit"
                disabled={isRunning || !promptInput.trim()}
                className="px-4 py-2 rounded-xl bg-gradient-to-r from-indigo-600 to-violet-600 text-white font-semibold text-xs shadow-md shadow-indigo-600/30 hover:shadow-indigo-600/50 disabled:opacity-50 transition-all flex items-center gap-1.5"
              >
                {isRunning ? (
                  <>
                    <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                    <span>Dispatching...</span>
                  </>
                ) : (
                  <>
                    <Play className="w-3.5 h-3.5 fill-white" />
                    <span>Run Agent</span>
                  </>
                )}
              </button>
            </div>
          </div>
        </form>
      </div>

      {/* Recent Subagent Tasks & Quick Roadmap Status */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        <div className="lg:col-span-2 bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
          <div className="flex items-center justify-between mb-6">
            <h2 className="text-base font-bold text-white flex items-center gap-2">
              <Clock className="w-4 h-4 text-indigo-400" />
              <span>Active Subagent Tasks</span>
            </h2>
            <button 
              onClick={() => onNavigate('tasks')}
              className="text-xs text-indigo-400 hover:text-indigo-300 font-semibold flex items-center gap-1"
            >
              <span>View All</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="space-y-3">
            {tasks.map((task) => (
              <div key={task.id} className="p-4 rounded-2xl bg-slate-950/60 border border-slate-800/80 flex items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="px-2 py-0.5 rounded text-[10px] font-mono font-bold uppercase bg-indigo-500/20 text-indigo-300 border border-indigo-500/30">
                      {task.role}
                    </span>
                    <h3 className="text-sm font-semibold text-white">{task.title}</h3>
                  </div>
                  <p className="text-xs text-slate-400 font-mono">{task.prompt}</p>
                </div>
                <div className="flex items-center gap-3">
                  <div className="text-right">
                    <span className={`text-xs font-semibold px-2 py-0.5 rounded-full ${
                      task.status === 'running' ? 'bg-amber-500/20 text-amber-300 border border-amber-500/30' :
                      task.status === 'completed' ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30' :
                      'bg-slate-800 text-slate-300'
                    }`}>
                      {task.status.toUpperCase()}
                    </span>
                    <p className="text-[11px] text-slate-500 font-mono mt-1">{task.startTime}</p>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Roadmap Milestones */}
        <div className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl flex flex-col justify-between">
          <div>
            <h2 className="text-base font-bold text-white mb-4 flex items-center gap-2">
              <Shield className="w-4 h-4 text-emerald-400" />
              <span>Roadmap Status (Dec 2026)</span>
            </h2>
            <div className="space-y-3">
              <div className="p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 flex items-center justify-between">
                <div>
                  <h4 className="text-xs font-bold text-white">P0: Core Reliability</h4>
                  <p className="text-[11px] text-slate-400">Foreground Service, Atomic Write, Approval Gate</p>
                </div>
                <span className="text-xs font-semibold text-emerald-400 font-mono">DONE</span>
              </div>

              <div className="p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 flex items-center justify-between">
                <div>
                  <h4 className="text-xs font-bold text-white">P1: Subagents & Git</h4>
                  <p className="text-[11px] text-slate-400">Parallel subagents, streaming, Git checkpoints</p>
                </div>
                <span className="text-xs font-semibold text-emerald-400 font-mono">DONE</span>
              </div>

              <div className="p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 flex items-center justify-between">
                <div>
                  <h4 className="text-xs font-bold text-white">P2: Dashboard & Queue</h4>
                  <p className="text-[11px] text-slate-400">Multi-task queue, diff central, token stats</p>
                </div>
                <span className="text-xs font-semibold text-indigo-400 font-mono">ACTIVE</span>
              </div>
            </div>
          </div>

          <div className="mt-6 pt-4 border-t border-slate-800 text-xs text-slate-400 flex items-center justify-between">
            <span>Version 1.0 (Build 1)</span>
            <span className="text-indigo-400 font-mono">FullAiContr</span>
          </div>
        </div>
      </div>
    </div>
  );
};
