import React from 'react';
import { ViewMode } from '../types';
import { 
  LayoutDashboard, 
  FolderGit2, 
  ListTree, 
  GitCompare, 
  BarChart3, 
  BookOpenCheck, 
  ShieldCheck, 
  Cpu,
  Terminal,
  Activity,
  Sparkles
} from 'lucide-react';

interface SidebarProps {
  currentView: ViewMode;
  onViewChange: (view: ViewMode) => void;
  activeTasksCount: number;
  healthStatus: 'passed' | 'warning' | 'failed';
}

export const Sidebar: React.FC<SidebarProps> = ({ currentView, onViewChange, activeTasksCount, healthStatus }) => {
  const navItems = [
    { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { id: 'workspace', label: 'Workspace IDE', icon: FolderGit2 },
    { id: 'tasks', label: 'Task Queue', icon: ListTree, badge: activeTasksCount > 0 ? activeTasksCount : undefined },
    { id: 'diffs', label: 'Diff Central', icon: GitCompare },
    { id: 'stats', label: 'Token & Quota', icon: BarChart3 },
    { id: 'skills', label: 'Skills & Memory', icon: BookOpenCheck },
    { id: 'health', label: 'Health & Tests', icon: ShieldCheck, alert: healthStatus === 'warning' },
    { id: 'models', label: 'Model Catalog', icon: Cpu },
  ];

  return (
    <aside className="w-72 bg-slate-900/95 backdrop-blur-xl border-r border-slate-800 flex flex-col h-screen select-none z-20">
      {/* Brand Header */}
      <div className="p-6 border-b border-slate-800/80 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-violet-600 via-indigo-600 to-cyan-400 flex items-center justify-center shadow-lg shadow-indigo-500/20 ring-1 ring-white/20">
            <Sparkles className="w-5 h-5 text-white animate-pulse" />
          </div>
          <div>
            <h1 className="font-bold text-white text-base tracking-tight flex items-center gap-1.5">
              FullAiContr
              <span className="text-[10px] font-mono px-1.5 py-0.5 rounded bg-indigo-500/20 text-indigo-300 border border-indigo-500/30">v2.7</span>
            </h1>
            <p className="text-xs text-slate-400 font-medium">Android AI Coding Suite</p>
          </div>
        </div>
      </div>

      {/* System Status Pill */}
      <div className="px-6 py-3 bg-slate-950/40 border-b border-slate-800/50 flex items-center justify-between text-xs">
        <div className="flex items-center gap-2">
          <span className="relative flex h-2 w-2">
            <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75"></span>
            <span className="relative inline-flex rounded-full h-2 w-2 bg-emerald-500"></span>
          </span>
          <span className="text-slate-300 font-medium">Multi-Route Engine</span>
        </div>
        <span className="font-mono text-[10px] text-emerald-400 bg-emerald-500/10 px-2 py-0.5 rounded-full border border-emerald-500/20">ONLINE</span>
      </div>

      {/* Navigation List */}
      <nav className="flex-1 px-4 py-4 space-y-1.5 overflow-y-auto">
        {navItems.map((item) => {
          const Icon = item.icon;
          const isActive = currentView === item.id;
          return (
            <button
              key={item.id}
              onClick={() => onViewChange(item.id as ViewMode)}
              className={`w-full flex items-center justify-between px-3.5 py-3 rounded-xl text-sm font-medium transition-all duration-200 group ${
                isActive
                  ? 'bg-gradient-to-r from-indigo-600/90 to-violet-600/90 text-white shadow-lg shadow-indigo-600/25 ring-1 ring-white/10'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/60'
              }`}
            >
              <div className="flex items-center gap-3">
                <Icon className={`w-4 h-4 transition-transform group-hover:scale-110 ${isActive ? 'text-white' : 'text-slate-400 group-hover:text-slate-200'}`} />
                <span>{item.label}</span>
              </div>
              <div className="flex items-center gap-1.5">
                {item.badge !== undefined && (
                  <span className="px-2 py-0.5 text-xs font-semibold rounded-full bg-amber-500/20 text-amber-300 border border-amber-500/30 animate-pulse">
                    {item.badge}
                  </span>
                )}
                {item.alert && (
                  <span className="w-2 h-2 rounded-full bg-amber-400"></span>
                )}
              </div>
            </button>
          );
        })}
      </nav>

      {/* Footer Info */}
      <div className="p-4 border-t border-slate-800/80 bg-slate-950/60">
        <div className="flex items-center justify-between text-xs text-slate-400">
          <span className="font-mono">172 JVM Tests</span>
          <span className="text-emerald-400 font-mono">100% Pass</span>
        </div>
        <div className="mt-2 text-[11px] text-slate-500 flex items-center gap-1">
          <Terminal className="w-3 h-3 text-indigo-400" />
          <span>EncryptedSharedPreferences Active</span>
        </div>
      </div>
    </aside>
  );
};
