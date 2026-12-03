import { useTranslation } from 'react-i18next';
import { ApiClientError } from '../api/client';
import ui from '../styles/ui.module.css';

interface Props {
  error: unknown;
  onRetry?: () => void;
}

export function ErrorNotice({ error, onRetry }: Props) {
  const { t } = useTranslation();
  if (!error) return null;

  const code = error instanceof ApiClientError ? error.code : 'INTERNAL';
  const message = t(`errors.${code}`, { defaultValue: t('errors.INTERNAL') });

  return (
    <div className={ui.alertError} role="alert">
      <div className={ui.spaceBetween}>
        <span>{message}</span>
        {onRetry && (
          <button type="button" className={ui.buttonSecondary} onClick={onRetry}>
            {t('app.retry')}
          </button>
        )}
      </div>
    </div>
  );
}
