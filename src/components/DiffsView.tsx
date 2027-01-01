import React from 'react';
import { DiffEntry } from '../types';
import { GitCompare, Plus, Minus, FileCode } from 'lucide-react';

interface DiffsViewProps {
  diffs: DiffEntry[];
}

export const DiffsView: React.FC<DiffsViewProps> = ({ diffs }) => {
  return (
    <div className="p-8 space-y-8 max-w-7xl mx-auto">
      <div className="flex items-center justify-between bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
        <div className="flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-indigo-600/20 text-indigo-400">
            <GitCompare className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white">Diff Central & LCS Patch Review</h1>
            <p className="text-xs text-slate-400">Unified diff visualization with line additions, deletions, and rollback checkpoints</p>
          </div>
        </div>
      </div>

      <div className="space-y-6">
        {diffs.map((diff) => (
          <div key={diff.id} className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-4">
            <div className="flex items-center justify-between pb-4 border-b border-slate-800">
              <div className="flex items-center gap-2">
                <FileCode className="w-4 h-4 text-indigo-400" />
                <span className="text-xs font-mono font-bold text-white">{diff.filePath}</span>
              </div>
              <div className="flex items-center gap-4 text-xs font-mono">
                <span className="text-emerald-400 flex items-center gap-1"><Plus className="w-3.5 h-3.5" /> +{diff.addedLines} lines</span>
                <span className="text-rose-400 flex items-center gap-1"><Minus className="w-3.5 h-3.5" /> -{diff.deletedLines} lines</span>
                <span className="text-slate-500">{diff.timestamp}</span>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 font-mono text-xs">
              <div className="bg-slate-950/80 border border-rose-500/20 rounded-2xl p-4 overflow-x-auto">
                <span className="text-[10px] text-rose-400 uppercase font-bold block mb-2">Previous Version</span>
                <pre className="text-rose-200 whitespace-pre-wrap leading-relaxed">{diff.oldContent}</pre>
              </div>
              <div className="bg-slate-950/80 border border-emerald-500/20 rounded-2xl p-4 overflow-x-auto">
                <span className="text-[10px] text-emerald-400 uppercase font-bold block mb-2">Updated Version</span>
                <pre className="text-emerald-200 whitespace-pre-wrap leading-relaxed">{diff.newContent}</pre>
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
