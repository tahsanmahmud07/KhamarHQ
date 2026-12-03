import { useEffect, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { LanguageSwitch } from './LanguageSwitch';
import styles from '../styles/layout.module.css';

export function Layout() {
  const { t } = useTranslation();
  const { serverWaking } = useAuth();
  const { farms, activeFarmId, setActiveFarmId } = useFarm();
  const navigate = useNavigate();
  const [isOffline, setIsOffline] = useState<boolean>(
    typeof navigator !== 'undefined' ? !navigator.onLine : false,
  );
  const isLocalhost =
    typeof window !== 'undefined' &&
    (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1');

  useEffect(() => {
    const goOffline = () => setIsOffline(true);
    const goOnline = () => setIsOffline(false);
    window.addEventListener('offline', goOffline);
    window.addEventListener('online', goOnline);
    return () => {
      window.removeEventListener('offline', goOffline);
      window.removeEventListener('online', goOnline);
    };
  }, []);

  const sideLinks = [
    { to: '/dashboard', label: t('nav.dashboard') },
    { to: '/animals', label: t('nav.animals') },
    { to: '/tasks', label: t('nav.tasks') },
    { to: '/finance', label: t('nav.finance') },
    { to: '/roadmap', label: t('nav.roadmap') },
    { to: '/health', label: t('nav.health') },
    { to: '/calculator', label: t('nav.calculator') },
    { to: '/qurbani', label: t('nav.qurbani') },
    { to: '/assistant', label: t('nav.assistant') },
    { to: '/onboarding', label: t('nav.onboarding') },
    { to: '/settings', label: t('nav.settings') },
  ];

  const bottomLinks = [
    { to: '/dashboard', label: t('nav.dashboard') },
    { to: '/animals', label: t('nav.animals') },
    { to: '/tasks', label: t('nav.tasks') },
    { to: '/finance', label: t('nav.finance') },
    { to: '/more', label: t('nav.more') },
  ];

  return (
    <div className={styles.shell}>
      <header className={styles.header}>
        <NavLink to="/dashboard" className={styles.brand}>
          <span>{t('app.name')}</span>
        </NavLink>
        <div className={styles.headerActions}>
          {farms.length > 0 && (
            <select
              className={styles.farmSelect}
              aria-label={t('app.switchFarm')}
              value={activeFarmId ?? ''}
              onChange={(e) => {
                if (e.target.value === '__new__') {
                  navigate('/onboarding');
                } else {
                  setActiveFarmId(e.target.value);
                }
              }}
            >
              {farms.map((farm) => (
                <option key={farm.id} value={farm.id}>
                  {farm.name}
                </option>
              ))}
              <option value="__new__">{t('app.newFarm')}</option>
            </select>
          )}
          <LanguageSwitch variant="header" />
        </div>
      </header>

      {isOffline && (
        <div className={styles.bannerOffline} role="status">
          {t('app.offlineBanner')}
        </div>
      )}

      {!isLocalhost && serverWaking && (
        <div className={styles.bannerWaking} role="status">
          {t('app.wakingUp')}
        </div>
      )}

      <div className={styles.body}>
        <nav className={styles.sidebar} aria-label="Main navigation">
          {sideLinks.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `${styles.sideLink} ${isActive ? styles.sideLinkActive : ''}`
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>

        <main className={styles.main}>
          <Outlet />
        </main>
      </div>

      <nav className={styles.bottomNav} aria-label="Mobile navigation">
        {bottomLinks.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }) =>
              `${styles.bottomLink} ${isActive ? styles.bottomLinkActive : ''}`
            }
          >
            {item.label}
          </NavLink>
        ))}
      </nav>
    </div>
  );
}
