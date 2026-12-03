import { FormEvent, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import type { TransactionCategory, TransactionType } from '../api/types';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { transactionSchema } from '../validation/schemas';
import { formatDate, formatMoney, todayIso } from '../utils/format';
import ui from '../styles/ui.module.css';

const EXPENSE_CATS: TransactionCategory[] = [
  'PURCHASE',
  'FEED',
  'MEDICINE',
  'VACCINE',
  'LABOR',
  'SHED',
  'EQUIPMENT',
  'OTHER',
];
const INCOME_CATS: TransactionCategory[] = ['SALE', 'MILK_SALE', 'OTHER'];

export function FinancePage() {
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarmId } = useFarm();
  const queryClient = useQueryClient();

  const [type, setType] = useState<TransactionType>('EXPENSE');
  const [category, setCategory] = useState<TransactionCategory>('FEED');
  const [amount, setAmount] = useState('');
  const [date, setDate] = useState(todayIso());
  const [animalId, setAnimalId] = useState('');
  const [note, setNote] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [successMsg, setSuccessMsg] = useState('');

  const txQuery = useQuery({
    queryKey: ['transactions', activeFarmId],
    queryFn: () => api.listTransactions(activeFarmId!),
    enabled: Boolean(activeFarmId),
  });

  const summaryQuery = useQuery({
    queryKey: ['finance-summary', activeFarmId],
    queryFn: () => api.getFinanceSummary(activeFarmId!),
    enabled: Boolean(activeFarmId),
  });

  const animalsQuery = useQuery({
    queryKey: ['animals', activeFarmId],
    queryFn: () => api.listAnimals(activeFarmId!),
    enabled: Boolean(activeFarmId),
  });

  const addMutation = useMutation({
    mutationFn: (payload: {
      type: TransactionType;
      category: TransactionCategory;
      amount: number;
      date: string;
      animalId?: string | null;
      note?: string | null;
    }) => api.addTransaction(activeFarmId!, payload),
    onSuccess: async () => {
      setSuccessMsg(t('finance.added'));
      setAmount('');
      setNote('');
      await queryClient.invalidateQueries({ queryKey: ['transactions', activeFarmId] });
      await queryClient.invalidateQueries({ queryKey: ['finance-summary', activeFarmId] });
      await queryClient.invalidateQueries({ queryKey: ['dashboard', activeFarmId] });
    },
  });

  if (!activeFarmId) {
    return <p>{t('onboarding.subtitle')}</p>;
  }

  const allowedCategories = type === 'EXPENSE' ? EXPENSE_CATS : INCOME_CATS;
  const animals = animalsQuery.data ?? [];
  const animalNameMap = new Map(animals.map((a) => [a.id, a.name]));

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldErrors({});
    setSuccessMsg('');
    const parsed = transactionSchema.safeParse({
      type,
      category,
      amount,
      date,
      animalId: animalId || undefined,
      note: note.trim() || undefined,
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
    addMutation.mutate({
      ...parsed.data,
      animalId: parsed.data.animalId ?? null,
      note: parsed.data.note ?? null,
    });
  }

  const summary = summaryQuery.data;
  const transactions = txQuery.data ?? [];

  return (
    <div className={ui.stack}>
      <h1>{t('finance.title')}</h1>

      <ErrorNotice
        error={txQuery.error ?? summaryQuery.error ?? addMutation.error}
        onRetry={() => {
          void txQuery.refetch();
          void summaryQuery.refetch();
        }}
      />
      {successMsg && <div className={ui.alertSuccess}>{successMsg}</div>}

      {summary && (
        <div className={ui.grid}>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('dashboard.income')}</div>
            <div className={ui.statValue}>{formatMoney(summary.totalIncome, language)}</div>
          </div>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('dashboard.expense')}</div>
            <div className={ui.statValue}>{formatMoney(summary.totalExpense, language)}</div>
          </div>
          <div className={ui.card}>
            <div className={ui.statLabel}>{t('dashboard.profit')}</div>
            <div className={ui.statValue}>{formatMoney(summary.profit, language)}</div>
          </div>
        </div>
      )}

      <form className={`${ui.card} ${ui.stack}`} onSubmit={handleSubmit} noValidate>
        <h2>{t('finance.addTitle')}</h2>
        <div className={ui.gridTwo}>
          <div className={ui.field}>
            <label htmlFor="tx-type" className={ui.label}>
              {t('finance.type')}
            </label>
            <select
              id="tx-type"
              className={ui.select}
              value={type}
              onChange={(e) => {
                const nextType = e.target.value as TransactionType;
                setType(nextType);
                setCategory(nextType === 'EXPENSE' ? 'FEED' : 'MILK_SALE');
              }}
            >
              <option value="EXPENSE">{t('enums.EXPENSE')}</option>
              <option value="INCOME">{t('enums.INCOME')}</option>
            </select>
          </div>

          <div className={ui.field}>
            <label htmlFor="tx-cat" className={ui.label}>
              {t('finance.category')}
            </label>
            <select
              id="tx-cat"
              className={ui.select}
              value={category}
              onChange={(e) => setCategory(e.target.value as TransactionCategory)}
            >
              {allowedCategories.map((c) => (
                <option key={c} value={c}>
                  {t(`enums.${c}`)}
                </option>
              ))}
            </select>
          </div>

          <div className={ui.field}>
            <label htmlFor="tx-amount" className={ui.label}>
              {t('finance.amount')}
            </label>
            <input
              id="tx-amount"
              className={ui.input}
              type="number"
              step="0.01"
              min="0.01"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
            />
            {fieldErrors.amount && <span className={ui.fieldError}>{t(fieldErrors.amount)}</span>}
          </div>

          <div className={ui.field}>
            <label htmlFor="tx-date" className={ui.label}>
              {t('finance.date')}
            </label>
            <input
              id="tx-date"
              className={ui.input}
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
            />
          </div>

          <div className={ui.field}>
            <label htmlFor="tx-animal" className={ui.label}>
              {t('finance.animal')}
            </label>
            <select
              id="tx-animal"
              className={ui.select}
              value={animalId}
              onChange={(e) => setAnimalId(e.target.value)}
            >
              <option value="">{t('finance.farmLevel')}</option>
              {animals.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.name} ({t(`enums.${a.species}`)})
                </option>
              ))}
            </select>
          </div>

          <div className={ui.field}>
            <label htmlFor="tx-note" className={ui.label}>
              {t('finance.note')}
            </label>
            <input
              id="tx-note"
              className={ui.input}
              value={note}
              onChange={(e) => setNote(e.target.value)}
            />
          </div>
        </div>

        <div>
          <button type="submit" className={ui.button} disabled={addMutation.isPending}>
            {addMutation.isPending ? t('app.loading') : t('app.add')}
          </button>
        </div>
      </form>

      {summary && (
        <div className={ui.gridTwo}>
          <section className={`${ui.card} ${ui.stack}`}>
            <h2>{t('finance.byCategory')}</h2>
            {Object.keys(summary.expenseByCategory).length === 0 ? (
              <p className={ui.muted}>{t('app.empty')}</p>
            ) : (
              <ul className={ui.list}>
                {Object.entries(summary.expenseByCategory).map(([cat, total]) => (
                  <li key={cat} className={ui.listItem}>
                    <span>{t(`enums.${cat}`)}</span>
                    <strong>{formatMoney(total, language)}</strong>
                  </li>
                ))}
              </ul>
            )}
          </section>

          <section className={`${ui.card} ${ui.stack}`}>
            <h2>{t('finance.byAnimal')}</h2>
            {Object.keys(summary.profitByAnimal).length === 0 ? (
              <p className={ui.muted}>{t('app.empty')}</p>
            ) : (
              <ul className={ui.list}>
                {Object.entries(summary.profitByAnimal).map(([id, total]) => (
                  <li key={id} className={ui.listItem}>
                    <span>{animalNameMap.get(id) ?? id}</span>
                    <strong>{formatMoney(total, language)}</strong>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      )}

      <section className={`${ui.card} ${ui.stack}`}>
        <h2>{t('finance.listTitle')}</h2>
        {txQuery.isLoading ? (
          <p>{t('app.loading')}</p>
        ) : transactions.length === 0 ? (
          <p className={ui.muted}>{t('finance.empty')}</p>
        ) : (
          <ul className={ui.list}>
            {transactions.map((tx) => (
              <li key={tx.id} className={ui.listItem}>
                <div>
                  <strong>{t(`enums.${tx.category}`)}</strong>
                  <div className={ui.muted}>
                    {formatDate(tx.date, language)}
                    {tx.note ? ` · ${tx.note}` : ''}
                  </div>
                </div>
                <span className={tx.type === 'INCOME' ? ui.badgeSuccess : ui.badgeDanger}>
                  {tx.type === 'INCOME' ? '+' : '-'}
                  {formatMoney(tx.amount, language)}
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
