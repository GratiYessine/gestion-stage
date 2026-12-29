import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { useLocation, useNavigate } from 'react-router';

export interface Notice {
  text: string;
  tone: 'good' | 'critical';
}

interface Notices {
  notice: Notice | null;
  /** Result of an action that stays on the page. */
  show: (text: string, tone?: Notice['tone']) => void;
  /** Opens another page, which shows the result. */
  leave: (to: string, text: string, tone?: Notice['tone']) => void;
}

const NoticesContext = createContext<Notices | null>(null);

/** The message above the page, which disappears when the user moves on. */
export function NoticesProvider({ children }: { children: ReactNode }) {
  const [notice, setNotice] = useState<Notice | null>(null);
  const next = useRef<Notice | null>(null);
  const { key } = useLocation();
  const navigate = useNavigate();

  useEffect(() => {
    setNotice(next.current);
    next.current = null;
  }, [key]);

  const show = useCallback((text: string, tone: Notice['tone'] = 'good') => {
    setNotice({ text, tone });
    window.scrollTo(0, 0);
  }, []);

  const leave = useCallback(
    (to: string, text: string, tone: Notice['tone'] = 'good') => {
      next.current = { text, tone };
      navigate(to);
    },
    [navigate],
  );

  const notices = useMemo(() => ({ notice, show, leave }), [notice, show, leave]);
  return <NoticesContext value={notices}>{children}</NoticesContext>;
}

export function useNotices() {
  const notices = useContext(NoticesContext);
  if (!notices) {
    throw new Error('NoticesProvider is missing');
  }
  return notices;
}
