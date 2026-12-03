import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import type { TaskFilter } from '../api/types';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { formatDate } from '../utils/format';
import ui from '../styles/ui.module.css';

export function TasksPage() {
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarmId } = useFarm();
  const queryClient = useQueryClient();

  const [filter, setFilter] = useState<TaskFilter>('week');
  const [successMsg, setSuccessMsg] = useState('');

  const tasksQuery = useQuery({
    queryKey: ['tasks', activeFarmId, filter],
    queryFn: () => api.listTasks(activeFarmId!, filter),
    enabled: Boolean(activeFarmId),
  });

  const completeMutation = useMutation({
    mutationFn: (taskId: string) => api.completeTask(activeFarmId!, taskId),
    onSuccess: async () => {
      setSuccessMsg(t('tasks.completed'));
      await queryClient.invalidateQueries({ queryKey: ['tasks', activeFarmId] });
      await queryClient.invalidateQueries({ queryKey: ['dashboard', activeFarmId] });
    },
  });

  if (!activeFarmId) {
    return <p>{t('onboarding.subtitle')}</p>;
  }

  const tabs: { key: TaskFilter; label: string }[] = [
    { key: 'week', label: t('tasks.tabWeek') },
    { key: 'overdue', label: t('tasks.tabOverdue') },
    { key: 'reminders', label: t('tasks.tabReminders') },
    { key: 'all', label: t('tasks.tabAll') },
  ];

  const tasks = tasksQuery.data ?? [];

  return (
    <div className={ui.stack}>
      <h1>{t('tasks.title')}</h1>

      <div className={ui.tabs} role="tablist">
        {tabs.map((tab) => (
          <button
            key={tab.key}
            type="button"
            role="tab"
            aria-selected={filter === tab.key}
            className={filter === tab.key ? ui.tabActive : ui.tab}
            onClick={() => {
              setFilter(tab.key);
              setSuccessMsg('');
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      <ErrorNotice
        error={tasksQuery.error ?? completeMutation.error}
        onRetry={() => void tasksQuery.refetch()}
      />
      {successMsg && <div className={ui.alertSuccess}>{successMsg}</div>}

      {tasksQuery.isLoading ? (
        <p>{t('app.loading')}</p>
      ) : tasks.length === 0 ? (
        <div className={ui.card}>
          <p className={ui.muted}>{t('tasks.empty')}</p>
        </div>
      ) : (
        <ul className={ui.list}>
          {tasks.map((task) => (
            <li key={task.id} className={ui.listItem}>
              <div>
                <strong>{task.title}</strong>
                <div className={ui.muted}>
                  {formatDate(task.dueDate, language)} · {t(`enums.${task.type}`)}
                </div>
              </div>
              {task.done ? (
                <span className={ui.badgeSuccess}>{t('roadmap.done')}</span>
              ) : (
                <button
                  type="button"
                  className={ui.button}
                  disabled={completeMutation.isPending}
                  onClick={() => completeMutation.mutate(task.id)}
                >
                  {t('tasks.markDone')}
                </button>
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
