import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { formatDate, formatMoney, formatNumber } from '../utils/format';
import ui from '../styles/ui.module.css';

export function DashboardPage() {
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarm, activeFarmId, isLoading: farmsLoading } = useFarm();

  const dashboardQuery = useQuery({
    queryKey: ['dashboard', activeFarmId],
    queryFn: () => api.getDashboard(activeFarmId!),
    enabled: Boolean(activeFarmId),
  });

  const remindersQuery = useQuery({
    queryKey: ['tasks', activeFarmId, 'reminders'],
    queryFn: () => api.listTasks(activeFarmId!, 'reminders'),
    enabled: Boolean(activeFarmId),
  });

  if (farmsLoading) {
    return <p>{t('app.loading')}</p>;
  }

  if (!activeFarmId || !activeFarm) {
    return (
      <div className={`${ui.card} ${ui.stack}`}>
        <h1>{t('dashboard.title')}</h1>
        <p>{t('onboarding.subtitle')}</p>
        <Link to="/onboarding" className={ui.button}>
          {t('onboarding.createButton')}
        </Link>
      </div>
    );
  }

  const summary = dashboardQuery.data;
  const reminders = remindersQuery.data ?? [];

  return (
    <div className={ui.stack}>
      <div className={ui.spaceBetween}>
        <div>
          <h1>{activeFarm.name}</h1>
          <span className={ui.badge}>{t(`enums.${activeFarm.goal}`)}</span>
        </div>
        <Link to="/animals" className={ui.button}>
          {t('animals.addTitle')}
        </Link>
      </div>

      <ErrorNotice
        error={dashboardQuery.error ?? remindersQuery.error}
        onRetry={() => {
          void dashboardQuery.refetch();
          void remindersQuery.refetch();
        }}
      />

      {dashboardQuery.isLoading ? (
        <p>{t('app.loading')}</p>
      ) : summary ? (
        <>
          <div className={ui.grid}>
            <div className={ui.card}>
              <div className={ui.statLabel}>{t('dashboard.animals')}</div>
              <div className={ui.statValue}>
                {Object.keys(summary.animalsBySpecies).length === 0
                  ? '0'
                  : Object.entries(summary.animalsBySpecies)
                      .map(([sp, count]) => `${t(`enums.${sp}`)}: ${formatNumber(count, language, 0)}`)
                      .join(', ')}
              </div>
            </div>
            <div className={ui.card}>
              <div className={ui.statLabel}>{t('dashboard.openTasks')}</div>
              <div className={ui.statValue}>{formatNumber(summary.openTasks, language, 0)}</div>
            </div>
            <div className={ui.card}>
              <div className={ui.statLabel}>{t('dashboard.overdueTasks')}</div>
              <div className={ui.statValue}>{formatNumber(summary.overdueTasks, language, 0)}</div>
            </div>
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

          <section className={`${ui.card} ${ui.stack}`}>
            <div className={ui.spaceBetween}>
              <h2>{t('dashboard.remindersTitle')}</h2>
              <Link to="/tasks">{t('nav.tasks')}</Link>
            </div>
            {remindersQuery.isLoading ? (
              <p>{t('app.loading')}</p>
            ) : reminders.length === 0 ? (
              <p className={ui.muted}>{t('dashboard.noReminders')}</p>
            ) : (
              <ul className={ui.list}>
                {reminders.map((task) => (
                  <li key={task.id} className={ui.listItem}>
                    <div>
                      <strong>{task.title}</strong>
                      <div className={ui.muted}>{formatDate(task.dueDate, language)}</div>
                    </div>
                    <span className={ui.badge}>{t(`enums.${task.type}`)}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </>
      ) : null}
    </div>
  );
}
