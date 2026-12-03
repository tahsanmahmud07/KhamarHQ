import { FormEvent, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useMutation, useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { qurbaniSchema } from '../validation/schemas';
import { formatNumber } from '../utils/format';
import ui from '../styles/ui.module.css';

function defaultTargetDate(): string {
  const d = new Date();
  d.setUTCDate(d.getUTCDate() + 90);
  return d.toISOString().slice(0, 10);
}

export function QurbaniTargetPage() {
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarmId } = useFarm();
  const [searchParams] = useSearchParams();

  const animalsQuery = useQuery({
    queryKey: ['animals', activeFarmId],
    queryFn: () => api.listAnimals(activeFarmId!),
    enabled: Boolean(activeFarmId),
  });

  const animals = animalsQuery.data ?? [];
  const [animalId, setAnimalId] = useState(searchParams.get('animalId') ?? '');
  const [targetKg, setTargetKg] = useState('340');
  const [targetDate, setTargetDate] = useState(defaultTargetDate());
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (!animalId && animals.length > 0) {
      setAnimalId(animals[0].id);
    }
  }, [animals, animalId]);

  const targetMutation = useMutation({
    mutationFn: (payload: { animalId: string; targetKg: number; targetDate: string }) =>
      api.calculateQurbaniTarget(activeFarmId!, payload.animalId, {
        targetKg: payload.targetKg,
        targetDate: payload.targetDate,
      }),
  });

  if (!activeFarmId) {
    return <p>{t('onboarding.subtitle')}</p>;
  }

  const selectedAnimal = animals.find((a) => a.id === animalId);

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldErrors({});
    const parsed = qurbaniSchema.safeParse({ animalId, targetKg, targetDate });
    if (!parsed.success) {
      const errs: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const k = String(issue.path[0] ?? 'form');
        if (!errs[k]) errs[k] = issue.message;
      }
      setFieldErrors(errs);
      return;
    }
    targetMutation.mutate(parsed.data);
  }

  const result = targetMutation.data;

  return (
    <div className={ui.stack}>
      <h1>{t('qurbani.title')}</h1>

      <ErrorNotice
        error={animalsQuery.error ?? targetMutation.error}
        onRetry={() => void animalsQuery.refetch()}
      />

      {animalsQuery.isLoading ? (
        <p>{t('app.loading')}</p>
      ) : animals.length === 0 ? (
        <div className={ui.card}>
          <p className={ui.muted}>{t('animals.empty')}</p>
        </div>
      ) : (
        <form className={`${ui.card} ${ui.stack}`} onSubmit={handleSubmit} noValidate>
          <div className={ui.field}>
            <label htmlFor="qt-animal" className={ui.label}>
              {t('qurbani.selectAnimal')}
            </label>
            <select
              id="qt-animal"
              className={ui.select}
              value={animalId}
              onChange={(e) => setAnimalId(e.target.value)}
            >
              {animals.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.name} ({t(`enums.${a.species}`)} — {formatNumber(a.weightKg, language, 1)} kg)
                </option>
              ))}
            </select>
            {selectedAnimal && (
              <span className={ui.muted}>
                {t('qurbani.currentWeight', {
                  kg: formatNumber(selectedAnimal.weightKg, language, 1),
                })}
              </span>
            )}
          </div>

          <div className={ui.gridTwo}>
            <div className={ui.field}>
              <label htmlFor="qt-kg" className={ui.label}>
                {t('qurbani.targetKg')}
              </label>
              <input
                id="qt-kg"
                className={ui.input}
                type="number"
                step="0.1"
                min="0.1"
                value={targetKg}
                onChange={(e) => setTargetKg(e.target.value)}
              />
              {fieldErrors.targetKg && (
                <span className={ui.fieldError}>{t(fieldErrors.targetKg)}</span>
              )}
            </div>

            <div className={ui.field}>
              <label htmlFor="qt-date" className={ui.label}>
                {t('qurbani.targetDate')}
              </label>
              <input
                id="qt-date"
                className={ui.input}
                type="date"
                value={targetDate}
                onChange={(e) => setTargetDate(e.target.value)}
              />
              {fieldErrors.targetDate && (
                <span className={ui.fieldError}>{t(fieldErrors.targetDate)}</span>
              )}
            </div>
          </div>

          <div>
            <button type="submit" className={ui.button} disabled={targetMutation.isPending}>
              {targetMutation.isPending ? t('app.loading') : t('qurbani.calculate')}
            </button>
          </div>
        </form>
      )}

      {result && (
        <div className={ui.grid}>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('qurbani.daysLeft')}</div>
            <div className={ui.statValue}>{formatNumber(result.daysLeft, language, 0)}</div>
          </div>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('qurbani.requiredGain')}</div>
            <div className={ui.statValue}>
              {formatNumber(result.requiredDailyGainKg, language, 2)} kg/day
            </div>
          </div>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('qurbani.realistic')}</div>
            <div className={result.realistic ? ui.alertSuccess : ui.alertError}>
              {result.realistic ? t('qurbani.realisticYes') : t('qurbani.realisticNo')}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
