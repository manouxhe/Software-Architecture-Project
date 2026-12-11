'use client';

import { useCallback, useEffect, useState } from 'react';

export type CurrentUser = {
  id: number;
  email: string;
  pseudo: string;
  role: 'ELEVE' | 'ADMIN';
  anneeEtudes: string | null;
};

export type ProfileUpdate = Pick<CurrentUser, 'pseudo' | 'anneeEtudes'>;

export function useCurrentUser() {
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let cancelled = false;

    async function loadUser() {
      setLoading(true);
      setError(null);
      try {
        const response = await fetch('/api/auth/me');
        if (response.status === 401) {
          await fetch('/api/auth/logout', { method: 'POST' }).catch(() => undefined);
          window.location.href = '/login';
          return;
        }
        if (!response.ok) throw new Error('Impossible de charger votre profil.');
        const currentUser = (await response.json()) as CurrentUser;
        if (!cancelled) setUser(currentUser);
      } catch (loadError) {
        if (!cancelled) {
          setError(loadError instanceof Error ? loadError.message : 'Une erreur est survenue.');
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    void loadUser();
    return () => {
      cancelled = true;
    };
  }, [reloadKey]);

  const retry = useCallback(() => setReloadKey((key) => key + 1), []);

  const updateCurrentUser = useCallback(async (profile: ProfileUpdate) => {
    const response = await fetch('/api/auth/me', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(profile),
    });

    if (!response.ok) {
      let message = 'Impossible d’enregistrer le profil.';
      try {
        const body = await response.json();
        message = body.detail ?? body.message ?? message;
      } catch {
        // Le backend peut renvoyer une réponse sans corps.
      }
      throw new Error(message);
    }

    const updatedUser = (await response.json()) as CurrentUser;
    setUser(updatedUser);
    return updatedUser;
  }, []);

  return { user, loading, error, retry, updateCurrentUser, isAdmin: user?.role === 'ADMIN' };
}
