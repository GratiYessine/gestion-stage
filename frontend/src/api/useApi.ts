import { useCallback, useEffect, useState } from 'react';
import { api, type ApiError } from './client';

export interface Request<T> {
  data?: T;
  error?: ApiError;
  /** Reads again, for example after an action. What was read before stays on screen. */
  reload: () => void;
}

/** Reads an address of the API, and again when the address changes. */
export function useApi<T>(url: string): Request<T> {
  const [answer, setAnswer] = useState<{ url: string; data?: T; error?: ApiError }>();
  const [version, setVersion] = useState(0);

  useEffect(() => {
    // An answer that arrives after the page has moved on is ignored
    let expected = true;
    api.get<T>(url).then(
      (data) => expected && setAnswer({ url, data }),
      (error: ApiError) => expected && setAnswer({ url, error }),
    );
    return () => {
      expected = false;
    };
  }, [url, version]);

  const reload = useCallback(() => setVersion((current) => current + 1), []);
  return answer?.url === url ? { data: answer.data, error: answer.error, reload } : { reload };
}
