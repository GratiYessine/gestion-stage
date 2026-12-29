/**
 * The only file that calls the API. The session is in a cookie that scripts cannot read;
 * every change also needs the token of the XSRF-TOKEN cookie, copied into a header.
 */

const SESSION = '/api/session';

/** A refusal of the API (RFC 9457): `message` can be shown as it is. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
    /** Reasons for each incorrect field. */
    readonly fields: Record<string, string[]> = {},
  ) {
    super(message);
  }
}

type Listener = (error: ApiError) => void;

let refusalListener: Listener = () => {};

/** Lets the session react when the API says it has ended. */
export function onRefusal(listener: Listener) {
  refusalListener = listener;
}

const token = () => document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1];

async function call(method: string, url: string, body?: BodyInit, type?: string): Promise<Response> {
  const headers: Record<string, string> = { Accept: 'application/json, application/problem+json' };
  if (type) {
    headers['Content-Type'] = type;
  }
  let response: Response;
  try {
    if (method !== 'GET') {
      if (!token()) {
        // Any answer gives the cookie, even a refusal
        await fetch(SESSION);
      }
      headers['X-XSRF-TOKEN'] = token() ?? '';
    }
    response = await fetch(url, { method, headers, body });
  } catch {
    throw new ApiError(0, 'NETWORK', 'Le serveur ne répond pas. Vérifiez votre connexion, puis réessayez.');
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    const error = new ApiError(
      response.status,
      problem.code ?? 'UNKNOWN',
      problem.detail ?? 'Une erreur est survenue. Réessayez dans un instant.',
      problem.fields,
    );
    refusalListener(error);
    throw error;
  }
  return response;
}

const json = (method: string, url: string, body?: unknown) =>
  body === undefined ? call(method, url) : call(method, url, JSON.stringify(body), 'application/json');

export const api = {
  get: async <T>(url: string): Promise<T> => (await call('GET', url)).json(),

  /** Runs an action, or creates something and returns its identifier when the API gives one. */
  post: async (url: string, body?: unknown): Promise<string | undefined> =>
    (await json('POST', url, body)).headers.get('Location')?.split('/').pop(),

  /** For the actions that answer with data. */
  postForData: async <T>(url: string): Promise<T> => (await json('POST', url)).json(),

  put: async (url: string, body: unknown): Promise<void> => {
    await json('PUT', url, body);
  },

  remove: async (url: string): Promise<void> => {
    await call('DELETE', url);
  },

  putFile: async (url: string, file: File): Promise<void> => {
    const body = new FormData();
    body.append('file', file);
    await call('PUT', url, body);
  },

  /** The login is sent as a form and not in JSON: Spring Security reads it. */
  login: async (email: string, password: string): Promise<void> => {
    await call('POST', SESSION, new URLSearchParams({ email, password }));
  },
};
