import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import ui from '../styles/ui.module.css';

export function MorePage() {
  const { t } = useTranslation();

  const items = [
    { to: '/roadmap', label: t('nav.roadmap') },
    { to: '/health', label: t('nav.health') },
    { to: '/calculator', label: t('nav.calculator') },
    { to: '/qurbani', label: t('nav.qurbani') },
    { to: '/assistant', label: t('nav.assistant') },
    { to: '/onboarding', label: t('nav.onboarding') },
    { to: '/settings', label: t('nav.settings') },
  ];

  return (
    <div className={ui.stack}>
      <h1>{t('nav.more')}</h1>
      <ul className={ui.list}>
        {items.map((item) => (
          <li key={item.to} className={ui.listItem}>
            <Link to={item.to} style={{ width: '100%', fontWeight: 600 }}>
              {item.label} →
            </Link>
          </li>
        ))}
      </ul>
    </div>
  );
}
