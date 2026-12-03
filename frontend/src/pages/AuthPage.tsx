import { FormEvent, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { api } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { LanguageSwitch } from '../components/LanguageSwitch';
import { loginSchema, registerSchema } from '../validation/schemas';
import ui from '../styles/ui.module.css';

export function AuthPage() {
  const { t } = useTranslation();
  const { setSession } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState(import.meta.env.VITE_USE_MOCKS === 'true' ? 'demo@khamar.local' : '');
  const [password, setPassword] = useState(import.meta.env.VITE_USE_MOCKS === 'true' ? 'password123' : '');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [apiError, setApiError] = useState<unknown>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setApiError(null);
    setFieldErrors({});

    const parsed =
      mode === 'login'
        ? loginSchema.safeParse({ email, password })
        : registerSchema.safeParse({ name, email, password });

    if (!parsed.success) {
      const errs: Record<string, string> = {};
      for (const issue of parsed.error.issues) {
        const key = String(issue.path[0] ?? 'form');
        if (!errs[key]) errs[key] = issue.message;
      }
      setFieldErrors(errs);
      return;
    }

    setSubmitting(true);
    try {
      const res =
        mode === 'login'
          ? await api.login({ email: parsed.data.email, password: parsed.data.password })
          : await api.register(parsed.data as { name: string; email: string; password: string });
      setSession(res);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setApiError(err);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className={ui.authWrap}>
      <div className={ui.authCard}>
        <div className={ui.spaceBetween}>
          <div>
            <h1>{t('app.name')}</h1>
            <p className={ui.muted}>{t('app.subtitle')}</p>
          </div>
          <LanguageSwitch variant="inline" />
        </div>

        <h2>{mode === 'login' ? t('auth.loginTitle') : t('auth.registerTitle')}</h2>

        {import.meta.env.VITE_USE_MOCKS === 'true' && (
          <div className={ui.alertWarning}>{t('auth.demoHint')}</div>
        )}

        <form className={ui.stack} onSubmit={handleSubmit} noValidate>
          <ErrorNotice error={apiError} />

          {mode === 'register' && (
            <div className={ui.field}>
              <label htmlFor="auth-name" className={ui.label}>
                {t('auth.name')}
              </label>
              <input
                id="auth-name"
                className={ui.input}
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                autoComplete="name"
              />
              {fieldErrors.name && <span className={ui.fieldError}>{t(fieldErrors.name)}</span>}
            </div>
          )}

          <div className={ui.field}>
            <label htmlFor="auth-email" className={ui.label}>
              {t('auth.email')}
            </label>
            <input
              id="auth-email"
              className={ui.input}
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              autoComplete="email"
            />
            {fieldErrors.email && <span className={ui.fieldError}>{t(fieldErrors.email)}</span>}
          </div>

          <div className={ui.field}>
            <label htmlFor="auth-password" className={ui.label}>
              {t('auth.password')}
            </label>
            <input
              id="auth-password"
              className={ui.input}
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
            />
            {fieldErrors.password && (
              <span className={ui.fieldError}>{t(fieldErrors.password)}</span>
            )}
          </div>

          <button type="submit" className={ui.button} disabled={submitting}>
            {submitting
              ? t('app.loading')
              : mode === 'login'
                ? t('auth.loginButton')
                : t('auth.registerButton')}
          </button>

          <button
            type="button"
            className={ui.buttonSecondary}
            onClick={() => {
              setMode(mode === 'login' ? 'register' : 'login');
              setFieldErrors({});
              setApiError(null);
            }}
          >
            {mode === 'login' ? t('auth.switchToRegister') : t('auth.switchToLogin')}
          </button>
        </form>
      </div>
    </div>
  );
}
