import { FormEvent, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { roadmapSchema } from '../validation/schemas';
import { formatDate, todayIso } from '../utils/format';
import ui from '../styles/ui.module.css';

export function RoadmapPage() {
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarm, activeFarmId } = useFarm();
  const queryClient = useQueryClient();

  const [budget, setBudget] = useState(String(activeFarm?.budget ?? 200000));
  const [startDate, setStartDate] = useState(todayIso());
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [successMsg, setSuccessMsg] = useState('');

  const tasksQuery = useQuery({
    queryKey: ['tasks', activeFarmId, 'all'],
    queryFn: () => api.listTasks(activeFarmId!, 'all'),
    enabled: Boolean(activeFarmId),
  });

  const buildMutation = useMutation({
    mutationFn: (payload: { budget: number; startDate: string }) =>
      api.buildRoadmap(activeFarmId!, payload),
    onSuccess: async () => {
      setSuccessMsg(t('roadmap.generated'));
      await queryClient.invalidateQueries({ queryKey: ['tasks', activeFarmId] });
      await queryClient.invalidateQueries({ queryKey: ['dashboard', activeFarmId] });
    },
  });

  if (!activeFarmId) {
    return <p>{t('onboarding.subtitle')}</p>;
  }

  const roadmapTasks = (tasksQuery.data ?? [])
    .filter((task) => task.type === 'ROADMAP')
    .sort((a, b) => a.dueDate.localeCompare(b.dueDate));

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldErrors({});
    setSuccessMsg('');
    const parsed = roadmapSchema.safeParse({ budget, startDate });
    if (!parsed.success) {
      const errs: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const k = String(issue.path[0] ?? 'form');
        if (!errs[k]) errs[k] = issue.message;
      }
      setFieldErrors(errs);
      return;
    }
    buildMutation.mutate(parsed.data);
  }

  return (
    <div className={ui.stack}>
      <div>
        <h1>{t('roadmap.title')}</h1>
        <p className={ui.muted}>{t('roadmap.subtitle')}</p>
      </div>

      <ErrorNotice error={tasksQuery.error ?? buildMutation.error} onRetry={() => void tasksQuery.refetch()} />
      {successMsg && <div className={ui.alertSuccess}>{successMsg}</div>}

      <form className={`${ui.card} ${ui.gridTwo}`} onSubmit={handleSubmit} noValidate>
        <div className={ui.field}>
          <label htmlFor="rm-budget" className={ui.label}>
            {t('roadmap.budget')}
          </label>
          <input
            id="rm-budget"
            className={ui.input}
            type="number"
            min="1"
            value={budget}
            onChange={(e) => setBudget(e.target.value)}
          />
          {fieldErrors.budget && <span className={ui.fieldError}>{t(fieldErrors.budget)}</span>}
        </div>

        <div className={ui.field}>
          <label htmlFor="rm-start" className={ui.label}>
            {t('roadmap.startDate')}
          </label>
          <input
            id="rm-start"
            className={ui.input}
            type="date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
          />
          {fieldErrors.startDate && <span className={ui.fieldError}>{t(fieldErrors.startDate)}</span>}
        </div>

        <div>
          <button type="submit" className={ui.button} disabled={buildMutation.isPending}>
            {buildMutation.isPending
              ? t('app.loading')
              : roadmapTasks.length > 0
                ? t('roadmap.regenerate')
                : t('roadmap.generate')}
          </button>
        </div>
      </form>

      {tasksQuery.isLoading ? (
        <p>{t('app.loading')}</p>
      ) : roadmapTasks.length === 0 ? (
        <div className={ui.card}>
          <p className={ui.muted}>{t('roadmap.empty')}</p>
        </div>
      ) : (
        <ol className={ui.list}>
          {roadmapTasks.map((step, idx) => (
            <li key={step.id} className={ui.listItem}>
              <div>
                <strong>
                  {idx + 1}. {step.title}
                </strong>
                <div className={ui.muted}>
                  {t('roadmap.due', { date: formatDate(step.dueDate, language) })}
                </div>
              </div>
              <span className={step.done ? ui.badgeSuccess : ui.badge}>
                {step.done ? t('roadmap.done') : t('roadmap.open')}
              </span>
            </li>
          ))}
        </ol>
      )}
    </div>
  );
}
