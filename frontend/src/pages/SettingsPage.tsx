import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import { LanguageSwitch } from '../components/LanguageSwitch';
import ui from '../styles/ui.module.css';

const APP_VERSION = '0.1.0';

export function SettingsPage() {
  const { t } = useTranslation();
  const { user, language, logout } = useAuth();

  return (
    <div className={ui.stack}>
      <h1>{t('settings.title')}</h1>

      {user && (
        <section className={`${ui.card} ${ui.stack}`}>
          <h2>{t('settings.account')}</h2>
          <div>
            <strong>{user.name}</strong>
            <div className={ui.muted}>{user.email}</div>
          </div>
        </section>
      )}

      <section className={`${ui.card} ${ui.stack}`}>
        <div className={ui.spaceBetween}>
          <div>
            <h2>{t('app.language')}</h2>
            <p className={ui.muted}>
              {t(`enums.${language}`)} — {t('settings.languageHint')}
            </p>
          </div>
          <LanguageSwitch variant="inline" />
        </div>
      </section>

      <section className={`${ui.card} ${ui.spaceBetween}`}>
        <span className={ui.muted}>{t('app.version', { version: APP_VERSION })}</span>
        <button type="button" className={ui.buttonDanger} onClick={logout}>
          {t('settings.logout')}
        </button>
      </section>
    </div>
  );
}
