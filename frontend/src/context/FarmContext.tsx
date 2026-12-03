import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { api } from '../api/endpoints';
import type { FarmDto } from '../api/types';
import { useAuth } from './AuthContext';

const FARM_STORAGE_KEY = 'khamar_active_farm_id';

interface FarmContextValue {
  farms: FarmDto[];
  activeFarm: FarmDto | null;
  activeFarmId: string | null;
  setActiveFarmId: (id: string) => void;
  isLoading: boolean;
  refetchFarms: () => Promise<unknown>;
}

const FarmContext = createContext<FarmContextValue | null>(null);

export function FarmProvider({ children }: { children: React.ReactNode }) {
  const { token } = useAuth();
  const [selectedId, setSelectedId] = useState<string | null>(() => {
    try {
      return localStorage.getItem(FARM_STORAGE_KEY);
    } catch {
      return null;
    }
  });

  const query = useQuery({
    queryKey: ['farms'],
    queryFn: api.listFarms,
    enabled: Boolean(token),
  });

  const farms = query.data ?? [];

  useEffect(() => {
    if (!farms.length) return;
    const valid = farms.some((f) => f.id === selectedId);
    if (!valid) {
      setSelectedId(farms[0].id);
      try {
        localStorage.setItem(FARM_STORAGE_KEY, farms[0].id);
      } catch {
        // ignore
      }
    }
  }, [farms, selectedId]);

  const setActiveFarmId = (id: string) => {
    setSelectedId(id);
    try {
      localStorage.setItem(FARM_STORAGE_KEY, id);
    } catch {
      // ignore
    }
  };

  const activeFarm = farms.find((f) => f.id === selectedId) ?? farms[0] ?? null;

  const value = useMemo<FarmContextValue>(
    () => ({
      farms,
      activeFarm,
      activeFarmId: activeFarm?.id ?? null,
      setActiveFarmId,
      isLoading: query.isLoading,
      refetchFarms: query.refetch,
    }),
    [farms, activeFarm, query.isLoading, query.refetch],
  );

  return <FarmContext.Provider value={value}>{children}</FarmContext.Provider>;
}

export function useFarm(): FarmContextValue {
  const ctx = useContext(FarmContext);
  if (!ctx) {
    throw new Error('useFarm must be used inside FarmProvider');
  }
  return ctx;
}
