import { FormEvent, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { roiSchema } from '../validation/schemas';
import { formatMoney, formatNumber } from '../utils/format';
import ui from '../styles/ui.module.css';

export function ProfitCalculatorPage() {
  const { t } = useTranslation();
  const { language } = useAuth();

  const [form, setForm] = useState({
    purchase: '60000',
    shed: '20000',
    equipment: '5000',
    otherSetup: '3000',
    feed: '6000',
    labor: '3000',
    medicine: '500',
    other: '500',
    expectedUnits: '300',
    pricePerUnit: '60',
    horizonMonths: '12',
  });
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const roiMutation = useMutation({
    mutationFn: api.calculateRoi,
  });

  function updateField(key: keyof typeof form, value: string) {
    setForm((prev) => ({ ...prev, [key]: value }));
  }

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldErrors({});
    const parsed = roiSchema.safeParse(form);
    if (!parsed.success) {
      const errs: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const k = String(issue.path[0] ?? 'form');
        if (!errs[k]) errs[k] = issue.message;
      }
      setFieldErrors(errs);
      return;
    }
    roiMutation.mutate(parsed.data);
  }

  const result = roiMutation.data;

  return (
    <div className={ui.stack}>
      <h1>{t('calculator.title')}</h1>

      <ErrorNotice error={roiMutation.error} />

      <form className={`${ui.card} ${ui.stack}`} onSubmit={handleSubmit} noValidate>
        <h2>{t('calculator.setupCosts')}</h2>
        <div className={ui.gridTwo}>
          {(['purchase', 'shed', 'equipment', 'otherSetup'] as const).map((k) => (
            <div key={k} className={ui.field}>
              <label htmlFor={`roi-${k}`} className={ui.label}>
                {t(`calculator.${k}`)}
              </label>
              <input
                id={`roi-${k}`}
                className={ui.input}
                type="number"
                min="0"
                value={form[k]}
                onChange={(e) => updateField(k, e.target.value)}
              />
              {fieldErrors[k] && <span className={ui.fieldError}>{t(fieldErrors[k])}</span>}
            </div>
          ))}
        </div>

        <h2>{t('calculator.monthlyCosts')}</h2>
        <div className={ui.gridTwo}>
          {(['feed', 'labor', 'medicine', 'other'] as const).map((k) => (
            <div key={k} className={ui.field}>
              <label htmlFor={`roi-${k}`} className={ui.label}>
                {t(`calculator.${k}`)}
              </label>
              <input
                id={`roi-${k}`}
                className={ui.input}
                type="number"
                min="0"
                value={form[k]}
                onChange={(e) => updateField(k, e.target.value)}
              />
              {fieldErrors[k] && <span className={ui.fieldError}>{t(fieldErrors[k])}</span>}
            </div>
          ))}
        </div>

        <h2>{t('calculator.revenueInputs')}</h2>
        <div className={ui.gridTwo}>
          {(['expectedUnits', 'pricePerUnit', 'horizonMonths'] as const).map((k) => (
            <div key={k} className={ui.field}>
              <label htmlFor={`roi-${k}`} className={ui.label}>
                {t(`calculator.${k}`)}
              </label>
              <input
                id={`roi-${k}`}
                className={ui.input}
                type="number"
                min={k === 'horizonMonths' ? '1' : '0'}
                value={form[k]}
                onChange={(e) => updateField(k, e.target.value)}
              />
              {fieldErrors[k] && <span className={ui.fieldError}>{t(fieldErrors[k])}</span>}
            </div>
          ))}
        </div>

        <div>
          <button type="submit" className={ui.button} disabled={roiMutation.isPending}>
            {roiMutation.isPending ? t('app.loading') : t('calculator.calculate')}
          </button>
        </div>
      </form>

      {result && (
        <div className={ui.grid}>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('calculator.totalInvestment')}</div>
            <div className={ui.statValue}>{formatMoney(result.totalInvestment, language)}</div>
          </div>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('calculator.monthlyCost')}</div>
            <div className={ui.statValue}>{formatMoney(result.monthlyCost, language)}</div>
          </div>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('calculator.monthlyRevenue')}</div>
            <div className={ui.statValue}>{formatMoney(result.monthlyRevenue, language)}</div>
          </div>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('calculator.breakEven')}</div>
            <div className={ui.statValue}>
              {result.breakEvenMonths === null
                ? t('calculator.notReachable')
                : t('calculator.breakEvenMonths', { months: result.breakEvenMonths })}
            </div>
          </div>
          <div className={ui.card}>
            <div className={ui.statLabel}>
              {t('calculator.roiPercent', { months: form.horizonMonths })}
            </div>
            <div className={ui.statValue}>{formatNumber(result.roiPercent, language, 2)}%</div>
          </div>
        </div>
      )}
    </div>
  );
}
