import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import ui from '../styles/ui.module.css';

interface Props {
  variant?: 'header' | 'inline';
}

export function LanguageSwitch({ variant = 'header' }: Props) {
  const { t } = useTranslation();
  const { language, setLanguage } = useAuth();
  const next = language === 'EN' ? 'BN' : 'EN';

  return (
    <button
      type="button"
      className={variant === 'header' ? ui.langButton : ui.buttonSecondary}
      aria-label={t('app.language')}
      onClick={() => void setLanguage(next)}
    >
      {next === 'BN' ? 'বাংলা' : 'EN'}
    </button>
  );
}
