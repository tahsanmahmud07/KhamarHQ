import { FormEvent, useState } from 'react';
import { useMutation, useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import type { Species } from '../api/types';
import { useAuth } from '../context/AuthContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { sanitizeHealthText } from '../utils/format';
import ui from '../styles/ui.module.css';

export function HealthGuidePage() {
  const { t } = useTranslation();
  const { language } = useAuth();

  const [species, setSpecies] = useState<Species>('COW');
  const [selected, setSelected] = useState<string[]>([]);
  const [freeText, setFreeText] = useState('');
  const [validationError, setValidationError] = useState('');

  const metaQuery = useQuery({
    queryKey: ['meta-options', language],
    queryFn: () => api.getMetaOptions(language),
  });

  const adviceMutation = useMutation({
    mutationFn: api.getHealthAdvice,
  });

  const symptomsList = metaQuery.data?.symptoms[species] ?? [];

  function toggleSymptom(key: string) {
    setSelected((prev) => (prev.includes(key) ? prev.filter((k) => k !== key) : [...prev, key]));
  }

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setValidationError('');
    const extras = freeText
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
    const combined = Array.from(new Set([...selected, ...extras]));
    if (combined.length === 0) {
      setValidationError(t('validation.symptomsMin'));
      return;
    }
    adviceMutation.mutate({ species, symptoms: combined, language });
  }

  const advice = adviceMutation.data;
  const safeAiExplanation = sanitizeHealthText(advice?.aiExplanation);

  return (
    <div className={ui.stack}>
      <div>
        <h1>{t('health.title')}</h1>
        <p className={ui.muted}>{t('health.subtitle')}</p>
      </div>

      <ErrorNotice
        error={metaQuery.error ?? adviceMutation.error}
        onRetry={() => void metaQuery.refetch()}
      />

      <form className={`${ui.card} ${ui.stack}`} onSubmit={handleSubmit} noValidate>
        <div className={ui.field}>
          <label htmlFor="hg-species" className={ui.label}>
            {t('health.species')}
          </label>
          <select
            id="hg-species"
            className={ui.select}
            value={species}
            onChange={(e) => {
              setSpecies(e.target.value as Species);
              setSelected([]);
            }}
          >
            <option value="COW">{t('enums.COW')}</option>
            <option value="GOAT">{t('enums.GOAT')}</option>
          </select>
        </div>

        <fieldset style={{ border: 'none', padding: 0, margin: 0 }}>
          <legend className={ui.label} style={{ marginBottom: '0.5rem' }}>
            {t('health.checklist')}
          </legend>
          {metaQuery.isLoading ? (
            <p>{t('app.loading')}</p>
          ) : (
            <div className={ui.checkboxGrid}>
              {symptomsList.map((item) => (
                <label key={item.key} className={ui.checkboxLabel}>
                  <input
                    type="checkbox"
                    checked={selected.includes(item.key)}
                    onChange={() => toggleSymptom(item.key)}
                  />
                  <span>{item.label}</span>
                </label>
              ))}
            </div>
          )}
        </fieldset>

        <div className={ui.field}>
          <label htmlFor="hg-free" className={ui.label}>
            {t('health.freeText')}
          </label>
          <input
            id="hg-free"
            className={ui.input}
            placeholder={t('health.freeTextPlaceholder')}
            value={freeText}
            onChange={(e) => setFreeText(e.target.value)}
          />
        </div>

        {validationError && <span className={ui.fieldError}>{validationError}</span>}

        <div>
          <button type="submit" className={ui.button} disabled={adviceMutation.isPending}>
            {adviceMutation.isPending ? t('app.loading') : t('health.getAdvice')}
          </button>
        </div>
      </form>

      {advice && (
        <section className={`${ui.card} ${ui.stack}`} aria-live="polite">
          {advice.callVetNow && (
            <div className={ui.alertEmergency} role="alert">
              {t('health.callVetBanner')}
            </div>
          )}

          <div>
            <span className={advice.severity === 'EMERGENCY' ? ui.badgeDanger : ui.badge}>
              {t('health.severity', { severity: t(`enums.${advice.severity}`) })}
            </span>
          </div>

          <div>
            <h2>{t('health.possibleIssues')}</h2>
            <ul>
              {advice.possibleIssues
                .map((s) => sanitizeHealthText(s))
                .filter((s): s is string => Boolean(s))
                .map((issue) => (
                  <li key={issue}>{issue}</li>
                ))}
            </ul>
          </div>

          <div>
            <h2>{t('health.firstAid')}</h2>
            <ul>
              {advice.firstAidSteps
                .map((s) => sanitizeHealthText(s))
                .filter((s): s is string => Boolean(s))
                .map((step) => (
                  <li key={step}>{step}</li>
                ))}
            </ul>
          </div>

          <div>
            <h3>{t('health.vetContact')}</h3>
            <p>{advice.vetContactHint}</p>
          </div>

          {safeAiExplanation && (
            <div>
              <h3>{t('health.aiNote')}</h3>
              <p>{safeAiExplanation}</p>
            </div>
          )}

          <div className={ui.alertWarning}>
            <strong>{t('health.disclaimerTitle')}: </strong>
            {advice.disclaimer}
          </div>
        </section>
      )}
    </div>
  );
}
