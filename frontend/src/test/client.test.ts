import { describe, expect, it, vi } from 'vitest';
import { api, type ApiError } from '../api/client';
import { fileSize, fullDate, initials, longDate, shortDate, time } from '../format';
import { created, done, NO_SESSION, ok, refused, serve } from './server';

describe('calls to the API', () => {
  it('sends the token of the cookie with every change, and only then', async () => {
    const { sent } = serve({ 'GET /api/admin/companies': ok([]), 'PUT /api/admin/companies/1': done });

    await api.get('/api/admin/companies');
    await api.put('/api/admin/companies/1', { name: 'Atelier' });

    expect(sent[0]?.headers['X-XSRF-TOKEN']).toBeUndefined();
    expect(sent[1]?.headers).toMatchObject({ 'X-XSRF-TOKEN': 'token-1', 'Content-Type': 'application/json' });
    expect(sent[1]?.body).toEqual({ name: 'Atelier' });
  });

  it('asks for a token first when the cookie is missing, as after a logout', async () => {
    document.cookie = 'XSRF-TOKEN=; path=/; max-age=0';
    const { sent } = serve({
      'GET /api/session': () => {
        document.cookie = 'XSRF-TOKEN=token-2; path=/';
        return NO_SESSION;
      },
      'POST /api/session': done,
    });

    await api.login('a@iit.test', 'secret & é');

    expect(sent.map(({ method }) => method)).toEqual(['GET', 'POST']);
    expect(sent[1]?.headers['X-XSRF-TOKEN']).toBe('token-2');
    expect(String(sent[1]?.body)).toBe('email=a%40iit.test&password=secret+%26+%C3%A9');
  });

  it('gives the identifier of what was created', async () => {
    serve({ 'POST /api/student/deliverables': created('/api/student/deliverables/42') });
    expect(await api.post('/api/student/deliverables', {})).toBe('42');
  });

  it('turns a refusal into an error that can be shown', async () => {
    serve({ 'DELETE /api/admin/students/3': refused(409, 'STUDENT_LINKED', 'Cet étudiant a au moins un stage.') });
    await expect(api.remove('/api/admin/students/3')).rejects.toMatchObject({
      status: 409,
      code: 'STUDENT_LINKED',
      message: 'Cet étudiant a au moins un stage.',
    } satisfies Partial<ApiError>);
  });

  it('explains a server that does not answer, or answers with something else', async () => {
    vi.stubGlobal('fetch', () => Promise.reject(new TypeError('Failed to fetch')));
    await expect(api.get('/api/session')).rejects.toThrow('Le serveur ne répond pas.');

    vi.stubGlobal('fetch', async () => new Response('<html>Bad gateway</html>', { status: 502 }));
    await expect(api.get('/api/session')).rejects.toThrow('Une erreur est survenue.');
  });
});

describe('formats', () => {
  it('writes the dates of the API without moving them to another day', () => {
    expect(shortDate('2026-12-08')).toBe('08/12/2026');
    expect(longDate('2026-12-08T23:30:00')).toBe('8 décembre 2026');
    expect(fullDate('2026-12-08T00:15')).toBe('mardi 8 décembre 2026');
    expect(time('2026-12-08T09:05:00')).toBe('09:05');
  });

  it('writes sizes like the server-rendered pages', () => {
    expect([10, 8548, 1024 * 1024, 5.25 * 1024 * 1024].map(fileSize)).toEqual(['1 Ko', '8 Ko', '1,0 Mo', '5,3 Mo']);
  });

  it('keeps two initials', () => {
    expect(['Yessine Grati', 'Inès Ben Salah', 'Zied'].map(initials)).toEqual(['YG', 'IB', 'Z']);
  });
});
