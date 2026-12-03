import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { configureApiClient } from '../api/client';
import { api } from '../api/endpoints';
import type { AuthResponse, Language, UserDto } from '../api/types';
import { persistLanguage } from '../i18n';

const TOKEN_STORAGE_KEY = 'khamar_auth_token';

interface AuthContextValue {
  token: string | null;
  user: UserDto | null;
  loading: boolean;
  serverWaking: boolean;
  language: Language;
  setSession: (auth: AuthResponse) => void;
  refreshMe: () => Promise<void>;
  setLanguage: (lang: Language) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function readStoredToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_STORAGE_KEY);
  } catch {
    return null;
  }
}

function writeStoredToken(token: string | null): void {
  try {
    if (token) {
      localStorage.setItem(TOKEN_STORAGE_KEY, token);
    } else {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
    }
  } catch {
    // ignore storage failures
  }
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const { i18n } = useTranslation();
  const queryClient = useQueryClient();
  const [token, setToken] = useState<string | null>(() => readStoredToken());
  const [user, setUser] = useState<UserDto | null>(null);
  const [loading, setLoading] = useState<boolean>(() => readStoredToken() !== null);
  const [serverWaking, setServerWaking] = useState(false);

  const language: Language = i18n.language === 'BN' ? 'BN' : 'EN';

  const logout = useCallback(() => {
    setToken(null);
    setUser(null);
    writeStoredToken(null);
  }, []);

  // Configure synchronously so initial child queries always receive the stored Bearer token
  configureApiClient({
    getToken: () => token,
    onUnauthorized: logout,
    onWakingChange: setServerWaking,
  });

  const applyLanguageLocally = useCallback(
    (lang: Language) => {
      persistLanguage(lang);
      void i18n.changeLanguage(lang);
    },
    [i18n],
  );

  const refreshMe = useCallback(async () => {
    if (!token) {
      setUser(null);
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const me = await api.getMe();
      setUser(me);
      applyLanguageLocally(me.language);
    } catch {
      // 401 is handled by logout callback
    } finally {
      setLoading(false);
    }
  }, [token, applyLanguageLocally]);

  useEffect(() => {
    if (token && !user) {
      void refreshMe();
    } else if (!token) {
      setLoading(false);
    }
  }, [token, user, refreshMe]);

  const setSession = useCallback(
    (auth: AuthResponse) => {
      writeStoredToken(auth.token);
      setToken(auth.token);
      setUser(auth.user);
      applyLanguageLocally(auth.user.language);
      setLoading(false);
    },
    [applyLanguageLocally],
  );

  const setLanguage = useCallback(
    async (lang: Language) => {
      applyLanguageLocally(lang);
      if (token) {
        try {
          const updated = await api.updateLanguage({ language: lang });
          setUser(updated);
          await queryClient.invalidateQueries();
        } catch {
          // keep local switch even if offline
        }
      }
    },
    [applyLanguageLocally, token, queryClient],
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      token,
      user,
      loading,
      serverWaking,
      language,
      setSession,
      refreshMe,
      setLanguage,
      logout,
    }),
    [token, user, loading, serverWaking, language, setSession, refreshMe, setLanguage, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
