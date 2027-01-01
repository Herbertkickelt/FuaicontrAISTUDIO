import React from 'react';
import { TokenStat } from '../types';
import { BarChart3, Zap, DollarSign, Calendar } from 'lucide-react';

interface StatsViewProps {
  stats: TokenStat[];
}

export const StatsView: React.FC<StatsViewProps> = ({ stats }) => {
  const totalPromptTokens = stats.reduce((acc, s) => acc + s.promptTokens, 0);
  const totalCompletionTokens = stats.reduce((acc, s) => acc + s.completionTokens, 0);
  const totalCost = stats.reduce((acc, s) => acc + s.costEstimate, 0);

  return (
    <div className="p-8 space-y-8 max-w-7xl mx-auto">
      <div className="flex items-center justify-between bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
        <div className="flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-indigo-600/20 text-indigo-400">
            <BarChart3 className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white">Token Statistics & Quota Calendar</h1>
            <p className="text-xs text-slate-400">Multi-provider token usage, cost estimates, and ZeroGPU/API quota tracking</p>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
          <span className="text-xs font-bold text-slate-400 uppercase tracking-wider">Total Tokens Used</span>
          <h3 className="text-2xl font-extrabold text-white mt-2 font-mono">{(totalPromptTokens + totalCompletionTokens).toLocaleString()}</h3>
          <p className="text-xs text-slate-500 mt-1 font-mono">{totalPromptTokens.toLocaleString()} prompt • {totalCompletionTokens.toLocaleString()} completion</p>
        </div>

        <div className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
          <span className="text-xs font-bold text-slate-400 uppercase tracking-wider">Estimated Cost</span>
          <h3 className="text-2xl font-extrabold text-emerald-400 mt-2 font-mono">${totalCost.toFixed(2)}</h3>
          <p className="text-xs text-slate-500 mt-1">Multi-route free tiers active</p>
        </div>

        <div className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
          <span className="text-xs font-bold text-slate-400 uppercase tracking-wider">IP Rotation / Tor Proxy</span>
          <h3 className="text-2xl font-extrabold text-indigo-400 mt-2 font-mono">Standby (127.0.0.1:9050)</h3>
          <p className="text-xs text-slate-500 mt-1">ZeroGPU 429 auto-retry fallback</p>
        </div>
      </div>

      <div className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-4">
        <h2 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
          <Zap className="w-4 h-4 text-indigo-400" />
          <span>Provider Breakdown</span>
        </h2>

        <div className="space-y-3">
          {stats.map((stat, idx) => (
            <div key={idx} className="p-4 rounded-2xl bg-slate-950/80 border border-slate-800/80 flex items-center justify-between">
              <div>
                <h4 className="text-sm font-bold text-white">{stat.provider}</h4>
                <p className="text-xs text-slate-400 font-mono mt-0.5">{stat.model}</p>
              </div>
              <div className="text-right font-mono">
                <span className="text-xs font-bold text-indigo-300">{(stat.promptTokens + stat.completionTokens).toLocaleString()} tokens</span>
                <p className="text-[11px] text-emerald-400 mt-0.5">${stat.costEstimate.toFixed(2)}</p>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
