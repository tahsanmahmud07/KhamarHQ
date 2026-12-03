import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import en from './en.json';
import bn from './bn.json';

const STORAGE_KEY = 'khamar_lang';

export function getInitialLanguage(): 'EN' | 'BN' {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved === 'BN' || saved === 'EN') {
      return saved;
    }
  } catch {
    // ignore storage errors in restricted contexts
  }
  return 'EN';
}

export function persistLanguage(lang: 'EN' | 'BN'): void {
  try {
    localStorage.setItem(STORAGE_KEY, lang);
  } catch {
    // ignore
  }
}

void i18n.use(initReactI18next).init({
  resources: {
    EN: { translation: en },
    BN: { translation: bn },
  },
  lng: getInitialLanguage(),
  fallbackLng: 'EN',
  interpolation: {
    escapeValue: false,
  },
});

export default i18n;
