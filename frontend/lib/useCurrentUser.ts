'use client';
import { useEffect, useState } from 'react';

export type CurrentUser = { id: number; email: string; pseudo: string; role: 'ELEVE' | 'ADMIN' };

// Renvoie l'utilisateur connecté (lu via GET /api/auth/me)
export function useCurrentUser() {
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetch('/api/auth/me')
      .then(async (res) => {
        if (res.status === 401) {
          // Session expirée : on efface le cookie et on renvoie vers /login
          await fetch('/api/auth/logout', { method: 'POST' });
          window.location.href = '/login';
          return null;
        }
        return res.ok ? res.json() : null;
      })
      .then(setUser)
      .finally(() => setLoading(false));
  }, []);

  return { user, loading, isAdmin: user?.role === 'ADMIN' };
}
