import React, { useState } from 'react';
import { AgentTask } from '../types';
import { ListTree, Play, Plus, CheckCircle2, Clock, AlertCircle, RefreshCw } from 'lucide-react';

interface TasksViewProps {
  tasks: AgentTask[];
  onAddTask: (task: AgentTask) => void;
}

export const TasksView: React.FC<TasksViewProps> = ({ tasks, onAddTask }) => {
  const [newTitle, setNewTitle] = useState('');
  const [newPrompt, setNewPrompt] = useState('');
  const [newRole, setNewRole] = useState<'coder' | 'explorer' | 'reviewer' | 'planner'>('coder');

  const handleCreateTask = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTitle.trim() || !newPrompt.trim()) return;
    const task: AgentTask = {
      id: `task-${Date.now()}`,
      title: newTitle,
      prompt: newPrompt,
      role: newRole,
      status: 'pending',
      progress: 0,
      depth: 1,
      startTime: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })
    };
    onAddTask(task);
    setNewTitle('');
    setNewPrompt('');
  };

  return (
    <div className="p-8 space-y-8 max-w-7xl mx-auto">
      <div className="flex items-center justify-between bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
        <div className="flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-indigo-600/20 text-indigo-400">
            <ListTree className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white">Multi-Task Queue & Subagent Dashboard</h1>
            <p className="text-xs text-slate-400">Manage autonomous subagent loops across 4 roles (Coder, Explorer, Reviewer, Planner)</p>
          </div>
        </div>
        <div className="flex items-center gap-2">
          <span className="px-3 py-1 rounded-xl bg-indigo-500/20 text-indigo-300 text-xs font-mono border border-indigo-500/30">
            {tasks.filter(t => t.status === 'running').length} Active Subagents
          </span>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Create Task Form */}
        <div className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-4">
          <h2 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
            <Plus className="w-4 h-4 text-indigo-400" />
            <span>Dispatch New Subagent Task</span>
          </h2>

          <form onSubmit={handleCreateTask} className="space-y-4">
            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1.5">Task Title</label>
              <input
                type="text"
                placeholder="e.g., Optimize database query performance"
                value={newTitle}
                onChange={(e) => setNewTitle(e.target.value)}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-xs text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1.5">Subagent Role</label>
              <select
                value={newRole}
                onChange={(e) => setNewRole(e.target.value as any)}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-xs text-white focus:outline-none focus:ring-2 focus:ring-indigo-500"
              >
                <option value="coder">Coder (Agent Loop + Tool Execution)</option>
                <option value="explorer">Explorer (Codebase & Test Coverage Scanner)</option>
                <option value="reviewer">Reviewer (Security Audit & Diff Checker)</option>
                <option value="planner">Planner (Roadmap & Step Breakdown)</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1.5">Agent Prompt / Instructions</label>
              <textarea
                rows={4}
                placeholder="Detailed prompt for the subagent loop..."
                value={newPrompt}
                onChange={(e) => setNewPrompt(e.target.value)}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl p-4 text-xs text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 resize-none font-mono"
              />
            </div>

            <button
              type="submit"
              className="w-full py-3 rounded-xl bg-gradient-to-r from-indigo-600 to-violet-600 text-white font-semibold text-xs shadow-lg shadow-indigo-600/30 hover:shadow-indigo-600/50 transition-all flex items-center justify-center gap-2"
            >
              <Play className="w-4 h-4 fill-white" />
              <span>Dispatch Subagent Task</span>
            </button>
          </form>
        </div>

        {/* Task Queue List */}
        <div className="lg:col-span-2 bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-4">
          <h2 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
            <Clock className="w-4 h-4 text-indigo-400" />
            <span>Task Execution Queue</span>
          </h2>

          <div className="space-y-4">
            {tasks.map((task) => (
              <div key={task.id} className="p-5 rounded-2xl bg-slate-950/80 border border-slate-800/80 space-y-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2.5">
                    <span className="px-2.5 py-1 rounded-md text-[10px] font-mono font-bold uppercase bg-indigo-500/20 text-indigo-300 border border-indigo-500/30">
                      {task.role}
                    </span>
                    <h3 className="text-sm font-bold text-white">{task.title}</h3>
                  </div>
                  <span className={`text-xs font-semibold px-3 py-1 rounded-full ${
                    task.status === 'running' ? 'bg-amber-500/20 text-amber-300 border border-amber-500/30 animate-pulse' :
                    task.status === 'completed' ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30' :
                    'bg-slate-800 text-slate-300'
                  }`}>
                    {task.status.toUpperCase()}
                  </span>
                </div>

                <p className="text-xs text-slate-400 font-mono bg-slate-900/80 p-3 rounded-xl border border-slate-800/50">
                  {task.prompt}
                </p>

                {task.result && (
                  <div className="text-xs text-emerald-300 bg-emerald-500/10 border border-emerald-500/20 p-3 rounded-xl">
                    <strong className="font-semibold">Result: </strong> {task.result}
                  </div>
                )}

                <div className="flex items-center justify-between text-xs text-slate-500 font-mono pt-2 border-t border-slate-800/50">
                  <span>Started: {task.startTime}</span>
                  <span>Depth: {task.depth} • Progress: {task.progress}%</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
