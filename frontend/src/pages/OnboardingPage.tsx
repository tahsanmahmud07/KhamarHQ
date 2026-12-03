import { FormEvent, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import type { Goal } from '../api/types';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { createFarmSchema } from '../validation/schemas';
import ui from '../styles/ui.module.css';

export function OnboardingPage() {
  const { t } = useTranslation();
  const { language } = useAuth();
  const { setActiveFarmId, refetchFarms } = useFarm();
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  const metaQuery = useQuery({
    queryKey: ['meta-options', language],
    queryFn: () => api.getMetaOptions(language),
  });

  const [name, setName] = useState('');
  const [goal, setGoal] = useState<Goal>('DAIRY');
  const [budget, setBudget] = useState('200000');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [successMsg, setSuccessMsg] = useState('');

  const createMutation = useMutation({
    mutationFn: api.createFarm,
    onSuccess: async (farm) => {
      setSuccessMsg(t('onboarding.created'));
      await queryClient.invalidateQueries({ queryKey: ['farms'] });
      await refetchFarms();
      setActiveFarmId(farm.id);
      navigate('/roadmap');
    },
  });

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldErrors({});
    setSuccessMsg('');
    const parsed = createFarmSchema.safeParse({ name, goal, budget });
    if (!parsed.success) {
      const errs: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const k = String(issue.path[0] ?? 'form');
        if (!errs[k]) errs[k] = issue.message;
      }
      setFieldErrors(errs);
      return;
    }
    createMutation.mutate(parsed.data);
  }

  const goals = metaQuery.data?.goals ?? ['DAIRY', 'BEEF', 'QURBANI', 'GOAT_MEAT'];

  return (
    <div className={ui.stack}>
      <div>
        <h1>{t('onboarding.title')}</h1>
        <p className={ui.muted}>{t('onboarding.subtitle')}</p>
      </div>

      <ErrorNotice error={metaQuery.error ?? createMutation.error} onRetry={() => void metaQuery.refetch()} />
      {successMsg && <div className={ui.alertSuccess}>{successMsg}</div>}

      <form className={`${ui.card} ${ui.stack}`} onSubmit={handleSubmit} noValidate>
        <div className={ui.field}>
          <label htmlFor="farm-name" className={ui.label}>
            {t('onboarding.farmName')}
          </label>
          <input
            id="farm-name"
            className={ui.input}
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
          {fieldErrors.name && <span className={ui.fieldError}>{t(fieldErrors.name)}</span>}
        </div>

        <div className={ui.field}>
          <label htmlFor="farm-goal" className={ui.label}>
            {t('onboarding.goal')}
          </label>
          <select
            id="farm-goal"
            className={ui.select}
            value={goal}
            onChange={(e) => setGoal(e.target.value as Goal)}
          >
            {goals.map((g) => (
              <option key={g} value={g}>
                {t(`enums.${g}`)}
              </option>
            ))}
          </select>
        </div>

        <div className={ui.field}>
          <label htmlFor="farm-budget" className={ui.label}>
            {t('onboarding.budget')}
          </label>
          <input
            id="farm-budget"
            className={ui.input}
            type="number"
            min="0"
            value={budget}
            onChange={(e) => setBudget(e.target.value)}
          />
          {fieldErrors.budget && <span className={ui.fieldError}>{t(fieldErrors.budget)}</span>}
        </div>

        <button type="submit" className={ui.button} disabled={createMutation.isPending}>
          {createMutation.isPending ? t('app.loading') : t('onboarding.createButton')}
        </button>
      </form>
    </div>
  );
}
