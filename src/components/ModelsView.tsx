import React, { useState } from 'react';
import { ModelInfo } from '../types';
import { Cpu, Search, Check, Zap, Eye, Wrench } from 'lucide-react';

interface ModelsViewProps {
  models: ModelInfo[];
}

export const ModelsView: React.FC<ModelsViewProps> = ({ models }) => {
  const [searchTerm, setSearchTerm] = useState('');

  return (
    <div className="p-8 space-y-8 max-w-7xl mx-auto">
      <div className="flex items-center justify-between bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
        <div className="flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-indigo-600/20 text-indigo-400">
            <Cpu className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white">Model Catalog (142 Models across 39 Providers)</h1>
            <p className="text-xs text-slate-400">Explore multi-route provider models, context windows, vision and tool-calling support</p>
          </div>
        </div>
        <div className="relative w-72">
          <Search className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
          <input
            type="text"
            placeholder="Search models or providers..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-4 py-2 text-xs text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 font-mono"
          />
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        {models
          .filter(m => m.name.toLowerCase().includes(searchTerm.toLowerCase()) || m.provider.toLowerCase().includes(searchTerm.toLowerCase()))
          .map((model) => (
            <div key={model.id} className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-4 flex flex-col justify-between">
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <span className="px-2.5 py-1 rounded-md text-[10px] font-mono font-bold uppercase bg-indigo-500/20 text-indigo-300 border border-indigo-500/30">
                    {model.provider}
                  </span>
                  <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-slate-800 text-slate-300 font-mono">
                    {model.speed}
                  </span>
                </div>
                <h3 className="text-base font-bold text-white">{model.name}</h3>
                <div className="text-xs text-slate-400 font-mono space-y-1">
                  <p>Context Window: {(model.contextWindow).toLocaleString()} tokens</p>
                </div>
              </div>

              <div className="pt-4 border-t border-slate-800 flex items-center justify-between text-xs text-slate-400">
                <div className="flex items-center gap-3">
                  <span className={`flex items-center gap-1 ${model.supportsVision ? 'text-emerald-400' : 'text-slate-600'}`}>
                    <Eye className="w-3.5 h-3.5" /> Vision
                  </span>
                  <span className={`flex items-center gap-1 ${model.supportsTools ? 'text-emerald-400' : 'text-slate-600'}`}>
                    <Wrench className="w-3.5 h-3.5" /> Tools
                  </span>
                </div>
                {model.freeTier && (
                  <span className="text-[10px] font-mono text-cyan-400 bg-cyan-500/10 px-2 py-0.5 rounded-full border border-cyan-500/20">FREE TIER</span>
                )}
              </div>
            </div>
          ))}
      </div>
    </div>
  );
};
