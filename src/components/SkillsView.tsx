import React from 'react';
import { SkillItem } from '../types';
import { BookOpenCheck, Shield, CheckCircle2 } from 'lucide-react';

interface SkillsViewProps {
  skills: SkillItem[];
}

export const SkillsView: React.FC<SkillsViewProps> = ({ skills }) => {
  return (
    <div className="p-8 space-y-8 max-w-7xl mx-auto">
      <div className="flex items-center justify-between bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
        <div className="flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-indigo-600/20 text-indigo-400">
            <BookOpenCheck className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white">Project Memory & Skills Library</h1>
            <p className="text-xs text-slate-400">Automatic system prompt injection via AGENT.md and .fullaicontr/skills/*.md</p>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {skills.map((skill) => (
          <div key={skill.id} className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-3">
            <div className="flex items-center justify-between">
              <span className="px-2.5 py-1 rounded-md text-[10px] font-mono font-bold uppercase bg-indigo-500/20 text-indigo-300 border border-indigo-500/30">
                {skill.category}
              </span>
              <span className="text-xs font-semibold text-emerald-400 flex items-center gap-1 font-mono">
                <CheckCircle2 className="w-3.5 h-3.5" /> ACTIVE
              </span>
            </div>
            <h3 className="text-base font-bold text-white">{skill.name}</h3>
            <p className="text-xs text-slate-300 font-mono bg-slate-950/80 p-4 rounded-2xl border border-slate-800/80 leading-relaxed">
              {skill.content}
            </p>
          </div>
        ))}
      </div>
    </div>
  );
};
