import React from 'react';
import { HealthCheckItem } from '../types';
import { ShieldCheck, CheckCircle2, AlertTriangle } from 'lucide-react';

interface HealthViewProps {
  healthChecks: HealthCheckItem[];
}

export const HealthView: React.FC<HealthViewProps> = ({ healthChecks }) => {
  return (
    <div className="p-8 space-y-8 max-w-7xl mx-auto">
      <div className="flex items-center justify-between bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl">
        <div className="flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-indigo-600/20 text-indigo-400">
            <ShieldCheck className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white">Health Checks & JUnit Test Suite Diagnostics</h1>
            <p className="text-xs text-slate-400">Automated verification of 172 JVM Unit Tests, workspace security, and provider credentials</p>
          </div>
        </div>
      </div>

      <div className="space-y-4">
        {healthChecks.map((hc) => (
          <div key={hc.id} className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-xl flex items-center justify-between gap-6">
            <div className="space-y-1">
              <div className="flex items-center gap-3">
                <span className="px-2.5 py-1 rounded-md text-[10px] font-mono font-bold uppercase bg-slate-800 text-slate-300 border border-slate-700">
                  {hc.category}
                </span>
                <h3 className="text-base font-bold text-white">{hc.name}</h3>
              </div>
              <p className="text-xs text-slate-400 font-mono">{hc.message}</p>
            </div>
            <div className="flex items-center gap-4">
              <span className="text-xs font-mono text-slate-500">{hc.lastChecked}</span>
              <span className={`text-xs font-semibold px-3 py-1 rounded-full flex items-center gap-1.5 ${
                hc.status === 'passed' ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30' :
                'bg-amber-500/20 text-amber-300 border border-amber-500/30'
              }`}>
                {hc.status === 'passed' ? <CheckCircle2 className="w-3.5 h-3.5" /> : <AlertTriangle className="w-3.5 h-3.5" />}
                {hc.status.toUpperCase()}
              </span>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
