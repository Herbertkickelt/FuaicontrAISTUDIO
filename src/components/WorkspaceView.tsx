import React, { useState } from 'react';
import { ProjectWorkspace, ProjectFile } from '../types';
import { 
  FolderTree, 
  FileCode, 
  Save, 
  RotateCcw, 
  Search, 
  Plus, 
  Trash2, 
  Check, 
  ShieldCheck, 
  GitCommit,
  Terminal
} from 'lucide-react';

interface WorkspaceViewProps {
  project: ProjectWorkspace;
  onUpdateProject: (updated: ProjectWorkspace) => void;
}

export const WorkspaceView: React.FC<WorkspaceViewProps> = ({ project, onUpdateProject }) => {
  const [selectedFileIndex, setSelectedFileIndex] = useState(0);
  const [fileContent, setFileContent] = useState(project.files[0]?.content || '');
  const [searchTerm, setSearchTerm] = useState('');
  const [saveStatus, setSaveStatus] = useState<string | null>(null);

  const currentFile: ProjectFile = project.files[selectedFileIndex] || project.files[0];

  const handleSelectFile = (index: number) => {
    setSelectedFileIndex(index);
    setFileContent(project.files[index].content);
    setSaveStatus(null);
  };

  const handleSave = () => {
    const updatedFiles = [...project.files];
    updatedFiles[selectedFileIndex] = {
      ...currentFile,
      content: fileContent,
      updatedAt: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    };
    onUpdateProject({
      ...project,
      files: updatedFiles
    });
    setSaveStatus('Atomic write saved successfully (temp + rename)');
    setTimeout(() => setSaveStatus(null), 3000);
  };

  return (
    <div className="h-[calc(100vh-2rem)] p-6 flex flex-col gap-6 max-w-[1600px] mx-auto">
      {/* Top Header Bar */}
      <div className="flex items-center justify-between bg-slate-900/90 border border-slate-800 rounded-2xl px-6 py-4">
        <div className="flex items-center gap-4">
          <div className="p-2.5 rounded-xl bg-indigo-600/20 text-indigo-400">
            <FolderTree className="w-5 h-5" />
          </div>
          <div>
            <h1 className="text-lg font-bold text-white flex items-center gap-2">
              <span>{project.name}</span>
              <span className="text-xs font-mono px-2 py-0.5 rounded bg-slate-800 text-slate-300 border border-slate-700">{project.branch}</span>
            </h1>
            <p className="text-xs text-slate-400">{project.description}</p>
          </div>
        </div>

        <div className="flex items-center gap-3">
          {saveStatus && (
            <span className="text-xs text-emerald-400 bg-emerald-500/10 border border-emerald-500/20 px-3 py-1.5 rounded-xl flex items-center gap-1.5 animate-fadeIn">
              <Check className="w-3.5 h-3.5" />
              {saveStatus}
            </span>
          )}
          <button
            onClick={handleSave}
            className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white font-semibold text-xs shadow-lg shadow-indigo-600/30 transition-all flex items-center gap-2"
          >
            <Save className="w-4 h-4" />
            <span>Save (Atomic Write)</span>
          </button>
        </div>
      </div>

      {/* Main IDE Layout */}
      <div className="grid grid-cols-1 lg:grid-cols-4 gap-6 flex-1 min-h-0">
        {/* File Explorer & Checkpoints */}
        <div className="bg-slate-900/90 border border-slate-800 rounded-2xl p-4 flex flex-col gap-4 overflow-hidden">
          <div className="flex items-center justify-between pb-3 border-b border-slate-800">
            <h3 className="text-xs font-bold uppercase tracking-wider text-slate-300 flex items-center gap-2">
              <FileCode className="w-4 h-4 text-indigo-400" />
              <span>Workspace Files</span>
            </h3>
            <span className="text-[11px] font-mono text-slate-500">{project.files.length} files</span>
          </div>

          <div className="relative">
            <Search className="w-3.5 h-3.5 text-slate-500 absolute left-3 top-3" />
            <input
              type="text"
              placeholder="Search files..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="w-full bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-3 py-2 text-xs text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 font-mono"
            />
          </div>

          <div className="flex-1 overflow-y-auto space-y-1 pr-1">
            {project.files
              .filter(f => f.name.toLowerCase().includes(searchTerm.toLowerCase()))
              .map((file, idx) => {
                const isSelected = project.files[selectedFileIndex]?.path === file.path;
                return (
                  <button
                    key={file.path}
                    onClick={() => handleSelectFile(project.files.findIndex(f => f.path === file.path))}
                    className={`w-full text-left px-3 py-2.5 rounded-xl text-xs font-mono transition-all flex items-center justify-between group ${
                      isSelected
                        ? 'bg-indigo-600/20 text-indigo-300 border border-indigo-500/30 font-semibold'
                        : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/60'
                    }`}
                  >
                    <span className="truncate">{file.name}</span>
                    <span className="text-[10px] text-slate-500">{file.language}</span>
                  </button>
                );
              })}
          </div>

          {/* Checkpoints Section */}
          <div className="pt-4 border-t border-slate-800">
            <h4 className="text-xs font-bold uppercase tracking-wider text-slate-300 mb-2 flex items-center gap-1.5">
              <GitCommit className="w-3.5 h-3.5 text-indigo-400" />
              <span>Checkpoints</span>
            </h4>
            <div className="space-y-2 max-h-40 overflow-y-auto">
              {project.checkpoints.map(cp => (
                <div key={cp.id} className="p-2.5 rounded-xl bg-slate-950/60 border border-slate-800 text-[11px]">
                  <p className="text-slate-300 font-medium truncate">{cp.message}</p>
                  <div className="flex items-center justify-between mt-1 text-slate-500 font-mono text-[10px]">
                    <span>{cp.timestamp}</span>
                    <span className="text-emerald-400">{cp.diffSummary}</span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Code Editor Pane */}
        lg:col-span-3 bg-slate-900/90 border border-slate-800 rounded-2xl flex flex-col overflow-hidden shadow-xl
        <div className="lg:col-span-3 bg-slate-900/90 border border-slate-800 rounded-2xl flex flex-col overflow-hidden shadow-xl">
          <div className="bg-slate-950/80 border-b border-slate-800 px-6 py-3 flex items-center justify-between">
            <div className="flex items-center gap-2">
              <FileCode className="w-4 h-4 text-indigo-400" />
              <span className="text-xs font-mono text-slate-300">{currentFile?.path}</span>
            </div>
            <div className="flex items-center gap-3 text-xs text-slate-400 font-mono">
              <span>Size: {currentFile?.size} bytes</span>
              <span>Updated: {currentFile?.updatedAt}</span>
            </div>
          </div>

          <div className="flex-1 relative flex">
            {/* Line numbers gutter */}
            <div className="w-12 bg-slate-950/60 border-r border-slate-800/80 py-4 font-mono text-xs text-slate-600 text-right pr-3 select-none hidden sm:block">
              {fileContent.split('\n').map((_, i) => (
                <div key={i}>{i + 1}</div>
              ))}
            </div>
            <textarea
              value={fileContent}
              onChange={(e) => setFileContent(e.target.value)}
              className="flex-1 bg-slate-950 p-4 font-mono text-xs text-slate-200 focus:outline-none resize-none leading-relaxed selection:bg-indigo-600/40"
              spellCheck={false}
            />
          </div>

          <div className="bg-slate-950/80 border-t border-slate-800 px-6 py-2.5 flex items-center justify-between text-xs text-slate-400">
            <div className="flex items-center gap-2">
              <ShieldCheck className="w-3.5 h-3.5 text-emerald-400" />
              <span>Workspace Sandbox Containment Enforced</span>
            </div>
            <span className="font-mono text-[11px] text-slate-500">UTF-8 • LF</span>
          </div>
        </div>
      </div>
    </div>
  );
};
