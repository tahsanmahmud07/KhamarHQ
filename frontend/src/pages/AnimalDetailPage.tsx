import { FormEvent, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import type { Severity } from '../api/types';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { WeightChart } from '../components/WeightChart';
import { healthRecordSchema, logWeightSchema } from '../validation/schemas';
import { formatDate, formatNumber, todayIso } from '../utils/format';
import ui from '../styles/ui.module.css';

export function AnimalDetailPage() {
  const { animalId } = useParams<{ animalId: string }>();
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarmId } = useFarm();
  const queryClient = useQueryClient();

  const [weightKg, setWeightKg] = useState('');
  const [weightDate, setWeightDate] = useState(todayIso());
  const [weightErrors, setWeightErrors] = useState<Record<string, string>>({});
  const [weightSuccess, setWeightSuccess] = useState('');

  const [symptom, setSymptom] = useState('');
  const [severity, setSeverity] = useState<Severity>('MILD');
  const [recordDate, setRecordDate] = useState(todayIso());
  const [note, setNote] = useState('');
  const [recordErrors, setRecordErrors] = useState<Record<string, string>>({});
  const [recordSuccess, setRecordSuccess] = useState('');

  const detailQuery = useQuery({
    queryKey: ['animal', activeFarmId, animalId],
    queryFn: () => api.getAnimal(activeFarmId!, animalId!),
    enabled: Boolean(activeFarmId && animalId),
  });

  const weightMutation = useMutation({
    mutationFn: (payload: { date: string; kg: number }) =>
      api.logWeight(activeFarmId!, animalId!, payload),
    onSuccess: async () => {
      setWeightSuccess(t('animals.weightLogged'));
      setWeightKg('');
      await queryClient.invalidateQueries({ queryKey: ['animal', activeFarmId, animalId] });
      await queryClient.invalidateQueries({ queryKey: ['animals', activeFarmId] });
    },
  });

  const healthRecordMutation = useMutation({
    mutationFn: (payload: { symptom: string; date: string; severity: Severity; note?: string }) =>
      api.addHealthRecord(activeFarmId!, animalId!, payload),
    onSuccess: async () => {
      setRecordSuccess(t('animals.healthRecordAdded'));
      setSymptom('');
      setNote('');
      await queryClient.invalidateQueries({ queryKey: ['animal', activeFarmId, animalId] });
    },
  });

  if (!activeFarmId || !animalId) {
    return <p>{t('errors.NOT_FOUND')}</p>;
  }

  function submitWeight(e: FormEvent) {
    e.preventDefault();
    setWeightErrors({});
    setWeightSuccess('');
    const parsed = logWeightSchema.safeParse({ date: weightDate, kg: weightKg });
    if (!parsed.success) {
      const errs: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const k = String(issue.path[0] ?? 'form');
        if (!errs[k]) errs[k] = issue.message;
      }
      setWeightErrors(errs);
      return;
    }
    weightMutation.mutate(parsed.data);
  }

  function submitHealthRecord(e: FormEvent) {
    e.preventDefault();
    setRecordErrors({});
    setRecordSuccess('');
    const parsed = healthRecordSchema.safeParse({
      symptom,
      date: recordDate,
      severity,
      note: note.trim() || undefined,
    });
    if (!parsed.success) {
      const errs: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const k = String(issue.path[0] ?? 'form');
        if (!errs[k]) errs[k] = issue.message;
      }
      setRecordErrors(errs);
      return;
    }
    healthRecordMutation.mutate(parsed.data);
  }

  const animal = detailQuery.data;

  return (
    <div className={ui.stack}>
      <div className={ui.spaceBetween}>
        <Link to="/animals" className={ui.buttonSecondary}>
          ← {t('app.back')}
        </Link>
        {animal && (
          <div className={ui.row}>
            <Link to={`/animals/${animal.id}/feed-plan`} className={ui.button}>
              {t('animals.viewFeedPlan')}
            </Link>
            <Link to={`/qurbani?animalId=${animal.id}`} className={ui.buttonSecondary}>
              {t('animals.qurbaniTarget')}
            </Link>
          </div>
        )}
      </div>

      <ErrorNotice
        error={detailQuery.error ?? weightMutation.error ?? healthRecordMutation.error}
        onRetry={() => void detailQuery.refetch()}
      />

      {detailQuery.isLoading ? (
        <p>{t('app.loading')}</p>
      ) : animal ? (
        <>
          <div className={ui.card}>
            <h1>{animal.name}</h1>
            <p className={ui.muted}>
              {t(`enums.${animal.species}`)} · {t(`enums.${animal.goal}`)} · {animal.ageMonths}{' '}
              mo · {formatNumber(animal.weightKg, language, 1)} kg
            </p>
          </div>

          <section className={`${ui.card} ${ui.stack}`}>
            <h2>{t('animals.weightHistory')}</h2>
            <WeightChart entries={animal.weightHistory} language={language} />

            {weightSuccess && <div className={ui.alertSuccess}>{weightSuccess}</div>}
            <form className={ui.gridTwo} onSubmit={submitWeight} noValidate>
              <div className={ui.field}>
                <label htmlFor="wt-kg" className={ui.label}>
                  {t('animals.weightKg')}
                </label>
                <input
                  id="wt-kg"
                  className={ui.input}
                  type="number"
                  step="0.1"
                  min="0.1"
                  value={weightKg}
                  onChange={(e) => setWeightKg(e.target.value)}
                />
                {weightErrors.kg && <span className={ui.fieldError}>{t(weightErrors.kg)}</span>}
              </div>

              <div className={ui.field}>
                <label htmlFor="wt-date" className={ui.label}>
                  {t('animals.date')}
                </label>
                <input
                  id="wt-date"
                  className={ui.input}
                  type="date"
                  value={weightDate}
                  onChange={(e) => setWeightDate(e.target.value)}
                />
                {weightErrors.date && (
                  <span className={ui.fieldError}>{t(weightErrors.date)}</span>
                )}
              </div>

              <div>
                <button type="submit" className={ui.button} disabled={weightMutation.isPending}>
                  {weightMutation.isPending ? t('app.loading') : t('animals.logWeight')}
                </button>
              </div>
            </form>
          </section>

          <section className={`${ui.card} ${ui.stack}`}>
            <h2>{t('animals.careSchedule')}</h2>
            {animal.careSchedule.length === 0 ? (
              <p className={ui.muted}>{t('app.empty')}</p>
            ) : (
              <ul className={ui.list}>
                {animal.careSchedule.map((dose) => (
                  <li key={`${dose.vaccineName}-${dose.dueAtAgeMonths}`} className={ui.listItem}>
                    <div>
                      <strong>{dose.label}</strong>
                      <div className={ui.muted}>
                        {t('animals.dueAtAge', { months: dose.dueAtAgeMonths })} ·{' '}
                        {dose.repeatEveryMonths
                          ? t('animals.repeatEvery', { months: dose.repeatEveryMonths })
                          : t('animals.oneTime')}
                      </div>
                    </div>
                    <span className={ui.badge}>{t(`enums.${dose.type}`)}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>

          <section className={`${ui.card} ${ui.stack}`}>
            <h2>{t('animals.healthRecords')}</h2>
            {animal.healthRecords.length === 0 ? (
              <p className={ui.muted}>{t('app.empty')}</p>
            ) : (
              <ul className={ui.list}>
                {animal.healthRecords.map((rec, i) => (
                  <li key={`${rec.date}-${rec.symptom}-${i}`} className={ui.listItem}>
                    <div>
                      <strong>{rec.symptom}</strong>
                      <div className={ui.muted}>
                        {formatDate(rec.date, language)}
                        {rec.note ? ` · ${rec.note}` : ''}
                      </div>
                    </div>
                    <span className={rec.severity === 'EMERGENCY' ? ui.badgeDanger : ui.badge}>
                      {t(`enums.${rec.severity}`)}
                    </span>
                  </li>
                ))}
              </ul>
            )}

            <h3>{t('animals.addHealthRecord')}</h3>
            {recordSuccess && <div className={ui.alertSuccess}>{recordSuccess}</div>}
            <form className={ui.gridTwo} onSubmit={submitHealthRecord} noValidate>
              <div className={ui.field}>
                <label htmlFor="hr-symptom" className={ui.label}>
                  {t('animals.symptom')}
                </label>
                <input
                  id="hr-symptom"
                  className={ui.input}
                  value={symptom}
                  onChange={(e) => setSymptom(e.target.value)}
                />
                {recordErrors.symptom && (
                  <span className={ui.fieldError}>{t(recordErrors.symptom)}</span>
                )}
              </div>

              <div className={ui.field}>
                <label htmlFor="hr-sev" className={ui.label}>
                  {t('animals.severity')}
                </label>
                <select
                  id="hr-sev"
                  className={ui.select}
                  value={severity}
                  onChange={(e) => setSeverity(e.target.value as Severity)}
                >
                  <option value="MILD">{t('enums.MILD')}</option>
                  <option value="MODERATE">{t('enums.MODERATE')}</option>
                  <option value="EMERGENCY">{t('enums.EMERGENCY')}</option>
                </select>
              </div>

              <div className={ui.field}>
                <label htmlFor="hr-date" className={ui.label}>
                  {t('animals.date')}
                </label>
                <input
                  id="hr-date"
                  className={ui.input}
                  type="date"
                  value={recordDate}
                  onChange={(e) => setRecordDate(e.target.value)}
                />
              </div>

              <div className={ui.field}>
                <label htmlFor="hr-note" className={ui.label}>
                  {t('animals.note')}
                </label>
                <input
                  id="hr-note"
                  className={ui.input}
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                />
              </div>

              <div>
                <button
                  type="submit"
                  className={ui.button}
                  disabled={healthRecordMutation.isPending}
                >
                  {healthRecordMutation.isPending ? t('app.loading') : t('app.save')}
                </button>
              </div>
            </form>
          </section>
        </>
      ) : null}
    </div>
  );
}
