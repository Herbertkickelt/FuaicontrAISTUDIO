import React, { useState } from 'react';
import { ViewMode, ProjectWorkspace, AgentTask } from './types';
import { 
  INITIAL_PROJECTS, 
  initialTasks as INITIAL_TASKS, 
  INITIAL_DIFFS, 
  INITIAL_TOKEN_STATS, 
  INITIAL_SKILLS, 
  INITIAL_HEALTH_CHECKS, 
  INITIAL_MODELS 
} from './data/mockData';
import { Sidebar } from './components/Sidebar';
import { DashboardView } from './components/DashboardView';
import { WorkspaceView } from './components/WorkspaceView';
import { TasksView } from './components/TasksView';
import { DiffsView } from './components/DiffsView';
import { StatsView } from './components/StatsView';
import { SkillsView } from './components/SkillsView';
import { HealthView } from './components/HealthView';
import { ModelsView } from './components/ModelsView';

export default function App() {
  const [currentView, setCurrentView] = useState<ViewMode>('dashboard');
  const [project, setProject] = useState<ProjectWorkspace>(INITIAL_PROJECTS[0]);
  const [tasks, setTasks] = useState<AgentTask[]>(INITIAL_TASKS);
  const [diffs, setDiffs] = useState(INITIAL_DIFFS);
  const [stats, setStats] = useState(INITIAL_TOKEN_STATS);
  const [skills, setSkills] = useState(INITIAL_SKILLS);
  const [healthChecks, setHealthChecks] = useState(INITIAL_HEALTH_CHECKS);
  const [models, setModels] = useState(INITIAL_MODELS);

  const handleAddTask = (newTask: AgentTask) => {
    setTasks([newTask, ...tasks]);
  };

  const handleUpdateProject = (updated: ProjectWorkspace) => {
    setProject(updated);
  };

  const activeTasksCount = tasks.filter(t => t.status === 'running').length;
  const hasHealthWarning = healthChecks.some(h => h.status === 'warning' || h.status === 'failed');

  return (
    <div className="flex h-screen bg-slate-950 text-slate-100 font-sans overflow-hidden">
      <Sidebar 
        currentView={currentView}
        onViewChange={setCurrentView}
        activeTasksCount={activeTasksCount}
        healthStatus={hasHealthWarning ? 'warning' : 'passed'}
      />

      <main className="flex-1 overflow-y-auto bg-gradient-to-br from-slate-950 via-slate-900 to-indigo-950">
        {currentView === 'dashboard' && (
          <DashboardView 
            projects={[project]} 
            tasks={tasks} 
            onNavigate={setCurrentView} 
          />
        )}
        {currentView === 'workspace' && (
          <WorkspaceView 
            project={project} 
            onUpdateProject={handleUpdateProject} 
          />
        )}
        {currentView === 'tasks' && (
          <TasksView 
            tasks={tasks} 
            onAddTask={handleAddTask} 
          />
        )}
        {currentView === 'diffs' && (
          <DiffsView 
            diffs={diffs} 
          />
        )}
        {currentView === 'stats' && (
          <StatsView 
            stats={stats} 
          />
        )}
        {currentView === 'skills' && (
          <SkillsView 
            skills={skills} 
          />
        )}
        {currentView === 'health' && (
          <HealthView 
            healthChecks={healthChecks} 
          />
        )}
        {currentView === 'models' && (
          <ModelsView 
            models={models} 
          />
        )}
      </main>
    </div>
  );
}
