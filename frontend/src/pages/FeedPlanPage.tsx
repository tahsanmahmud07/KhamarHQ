import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { formatMoney, formatNumber } from '../utils/format';
import ui from '../styles/ui.module.css';

export function FeedPlanPage() {
  const { animalId } = useParams<{ animalId: string }>();
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarmId } = useFarm();

  const animalQuery = useQuery({
    queryKey: ['animal', activeFarmId, animalId],
    queryFn: () => api.getAnimal(activeFarmId!, animalId!),
    enabled: Boolean(activeFarmId && animalId),
  });

  const feedQuery = useQuery({
    queryKey: ['feed-plan', activeFarmId, animalId, language],
    queryFn: () => api.getFeedPlan(activeFarmId!, animalId!),
    enabled: Boolean(activeFarmId && animalId),
  });

  if (!activeFarmId || !animalId) {
    return <p>{t('errors.NOT_FOUND')}</p>;
  }

  return (
    <div className={ui.stack}>
      <div className={ui.row}>
        <Link to={`/animals/${animalId}`} className={ui.buttonSecondary}>
          ← {t('app.back')}
        </Link>
      </div>

      <div>
        <h1>{t('feed.title')}</h1>
        {animalQuery.data && (
          <p className={ui.muted}>
            {animalQuery.data.name} ({t(`enums.${animalQuery.data.species}`)},{' '}
            {formatNumber(animalQuery.data.weightKg, language, 1)} kg)
          </p>
        )}
      </div>

      <ErrorNotice
        error={feedQuery.error ?? animalQuery.error}
        onRetry={() => void feedQuery.refetch()}
      />

      {feedQuery.isLoading ? (
        <p>{t('app.loading')}</p>
      ) : feedQuery.data ? (
        <div className={`${ui.card} ${ui.stack}`}>
          <ul className={ui.list}>
            {feedQuery.data.items.map((item) => (
              <li key={item.feedKey} className={ui.listItem}>
                <strong>{item.feedName}</strong>
                <span>
                  {t('feed.kgPerDay', { kg: formatNumber(item.kgPerDay, language, 2) })}
                </span>
              </li>
            ))}
          </ul>
          <div className={ui.spaceBetween}>
            <strong>{t('feed.dailyCost')}</strong>
            <span className={ui.statValue}>
              {formatMoney(feedQuery.data.dailyCost, language)}
            </span>
          </div>
        </div>
      ) : null}
    </div>
  );
}
