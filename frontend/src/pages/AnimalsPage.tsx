import { FormEvent, useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import type { Goal, Species } from '../api/types';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { createAnimalSchema } from '../validation/schemas';
import { formatNumber, todayIso } from '../utils/format';
import ui from '../styles/ui.module.css';

export function AnimalsPage() {
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarmId } = useFarm();
  const queryClient = useQueryClient();

  const [species, setSpecies] = useState<Species>('COW');
  const [name, setName] = useState('');
  const [ageMonths, setAgeMonths] = useState('12');
  const [weightKg, setWeightKg] = useState('200');
  const [goal, setGoal] = useState<Goal>('DAIRY');
  const [acquiredOn, setAcquiredOn] = useState(todayIso());
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [successMsg, setSuccessMsg] = useState('');

  const metaQuery = useQuery({
    queryKey: ['meta-options', language],
    queryFn: () => api.getMetaOptions(language),
  });

  const animalsQuery = useQuery({
    queryKey: ['animals', activeFarmId],
    queryFn: () => api.listAnimals(activeFarmId!),
    enabled: Boolean(activeFarmId),
  });

  const addMutation = useMutation({
    mutationFn: (payload: {
      species: Species;
      name: string;
      ageMonths: number;
      weightKg: number;
      goal: Goal;
      acquiredOn: string;
    }) => api.addAnimal(activeFarmId!, payload),
    onSuccess: async () => {
      setSuccessMsg(t('animals.added'));
      setName('');
      await queryClient.invalidateQueries({ queryKey: ['animals', activeFarmId] });
      await queryClient.invalidateQueries({ queryKey: ['dashboard', activeFarmId] });
      await queryClient.invalidateQueries({ queryKey: ['tasks', activeFarmId] });
    },
  });

  if (!activeFarmId) {
    return <p>{t('onboarding.subtitle')}</p>;
  }

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldErrors({});
    setSuccessMsg('');
    const parsed = createAnimalSchema.safeParse({
      species,
      name,
      ageMonths,
      weightKg,
      goal,
      acquiredOn,
    });
    if (!parsed.success) {
      const errs: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const k = String(issue.path[0] ?? 'form');
        if (!errs[k]) errs[k] = issue.message;
      }
      setFieldErrors(errs);
      return;
    }
    addMutation.mutate(parsed.data);
  }

  const speciesOptions = metaQuery.data?.species ?? ['COW', 'GOAT', 'SHEEP'];
  const goalOptions = metaQuery.data?.goals ?? ['DAIRY', 'BEEF', 'QURBANI', 'GOAT_MEAT'];
  const animals = animalsQuery.data ?? [];

  return (
    <div className={ui.stack}>
      <h1>{t('animals.title')}</h1>

      <ErrorNotice
        error={animalsQuery.error ?? addMutation.error}
        onRetry={() => void animalsQuery.refetch()}
      />
      {successMsg && <div className={ui.alertSuccess}>{successMsg}</div>}

      <form className={`${ui.card} ${ui.stack}`} onSubmit={handleSubmit} noValidate>
        <h2>{t('animals.addTitle')}</h2>
        <div className={ui.gridTwo}>
          <div className={ui.field}>
            <label htmlFor="an-species" className={ui.label}>
              {t('animals.species')}
            </label>
            <select
              id="an-species"
              className={ui.select}
              value={species}
              onChange={(e) => setSpecies(e.target.value as Species)}
            >
              {speciesOptions.map((s) => (
                <option key={s} value={s}>
                  {t(`enums.${s}`)}
                </option>
              ))}
            </select>
          </div>

          <div className={ui.field}>
            <label htmlFor="an-name" className={ui.label}>
              {t('animals.name')}
            </label>
            <input
              id="an-name"
              className={ui.input}
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
            {fieldErrors.name && <span className={ui.fieldError}>{t(fieldErrors.name)}</span>}
          </div>

          <div className={ui.field}>
            <label htmlFor="an-age" className={ui.label}>
              {t('animals.ageMonths')}
            </label>
            <input
              id="an-age"
              className={ui.input}
              type="number"
              min="0"
              value={ageMonths}
              onChange={(e) => setAgeMonths(e.target.value)}
            />
            {fieldErrors.ageMonths && (
              <span className={ui.fieldError}>{t(fieldErrors.ageMonths)}</span>
            )}
          </div>

          <div className={ui.field}>
            <label htmlFor="an-weight" className={ui.label}>
              {t('animals.weightKg')}
            </label>
            <input
              id="an-weight"
              className={ui.input}
              type="number"
              step="0.1"
              min="0.1"
              value={weightKg}
              onChange={(e) => setWeightKg(e.target.value)}
            />
            {fieldErrors.weightKg && (
              <span className={ui.fieldError}>{t(fieldErrors.weightKg)}</span>
            )}
          </div>

          <div className={ui.field}>
            <label htmlFor="an-goal" className={ui.label}>
              {t('animals.goal')}
            </label>
            <select
              id="an-goal"
              className={ui.select}
              value={goal}
              onChange={(e) => setGoal(e.target.value as Goal)}
            >
              {goalOptions.map((g) => (
                <option key={g} value={g}>
                  {t(`enums.${g}`)}
                </option>
              ))}
            </select>
          </div>

          <div className={ui.field}>
            <label htmlFor="an-date" className={ui.label}>
              {t('animals.acquiredOn')}
            </label>
            <input
              id="an-date"
              className={ui.input}
              type="date"
              value={acquiredOn}
              onChange={(e) => setAcquiredOn(e.target.value)}
            />
            {fieldErrors.acquiredOn && (
              <span className={ui.fieldError}>{t(fieldErrors.acquiredOn)}</span>
            )}
          </div>
        </div>

        <div>
          <button type="submit" className={ui.button} disabled={addMutation.isPending}>
            {addMutation.isPending ? t('app.loading') : t('app.add')}
          </button>
        </div>
      </form>

      {animalsQuery.isLoading ? (
        <p>{t('app.loading')}</p>
      ) : animals.length === 0 ? (
        <div className={ui.card}>
          <p className={ui.muted}>{t('animals.empty')}</p>
        </div>
      ) : (
        <ul className={ui.list}>
          {animals.map((animal) => (
            <li key={animal.id} className={ui.listItem}>
              <div>
                <strong>{animal.name}</strong>
                <div className={ui.muted}>
                  {t(`enums.${animal.species}`)} · {t(`enums.${animal.goal}`)} ·{' '}
                  {formatNumber(animal.weightKg, language, 1)} kg
                </div>
              </div>
              <div className={ui.row}>
                <Link to={`/animals/${animal.id}`} className={ui.buttonSecondary}>
                  {t('animals.detailTitle')}
                </Link>
                <Link to={`/animals/${animal.id}/feed-plan`} className={ui.button}>
                  {t('animals.viewFeedPlan')}
                </Link>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
