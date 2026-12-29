import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { api, onRefusal } from './api/client';
import type { Role, SessionUser } from './api/types';

/** Why the login page is shown again. */
export type Ending = 'logout' | 'expired' | 'password';

interface Session {
  /** Undefined until the server has answered, null when nobody is logged in. */
  user: SessionUser | null | undefined;
  ending: Ending | null;
  login: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  /** The server has just ended the session, because the password has changed. */
  passwordChanged: () => void;
}

const SessionContext = createContext<Session | null>(null);

export const homes: Record<Role, string> = { ADMIN: '/admin', TEACHER: '/enseignant', STUDENT: '/etudiant' };

/**
 * Who is logged in, according to the server. Nothing is kept in the browser: after a
 * reload, the server is asked again.
 */
export function SessionProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<SessionUser | null>();
  const [ending, setEnding] = useState<Ending | null>(null);
  const known = useRef(false);

  const read = useCallback(async () => {
    const found = await api.get<SessionUser>('/api/session');
    known.current = true;
    setUser(found);
  }, []);

  useEffect(() => {
    onRefusal((error) => {
      if (error.code === 'UNAUTHENTICATED') {
        if (known.current) {
          known.current = false;
          setEnding('expired');
        }
        setUser(null);
      } else if (error.code === 'PASSWORD_CHANGE_REQUIRED') {
        setUser((current) => current && { ...current, passwordTemporary: true });
      }
    });
    read().catch(() => setUser((current) => current ?? null));
    return () => onRefusal(() => {});
  }, [read]);

  const session = useMemo<Session>(() => {
    const end = (reason: Ending) => {
      known.current = false;
      setEnding(reason);
      setUser(null);
    };
    return {
      user,
      ending,
      login: async (email, password) => {
        await api.login(email, password);
        setEnding(null);
        await read();
      },
      logout: async () => {
        await api.remove('/api/session');
        end('logout');
      },
      passwordChanged: () => end('password'),
    };
  }, [user, ending, read]);

  return <SessionContext value={session}>{children}</SessionContext>;
}

export function useSession() {
  const session = useContext(SessionContext);
  if (!session) {
    throw new Error('SessionProvider is missing');
  }
  return session;
}
