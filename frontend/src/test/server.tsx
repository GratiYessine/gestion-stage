import { render } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { vi } from 'vitest';
import { App } from '../App';
import type { Internship, Role, SessionUser, Step } from '../api/types';

interface Answer {
  status: number;
  body?: unknown;
  location?: string;
}

export interface Sent {
  method: string;
  url: string;
  headers: Record<string, string>;
  body: unknown;
}

type Route = Answer | ((sent: Sent) => Answer);

export const ok = (body: unknown): Answer => ({ status: 200, body });
export const done: Answer = { status: 204 };
export const created = (location: string): Answer => ({ status: 201, location });
export const refused = (status: number, code: string, detail: string, fields?: Record<string, string[]>): Answer => ({
  status,
  body: { status, code, detail, fields },
});

export const NO_SESSION = refused(401, 'UNAUTHENTICATED', 'Connectez-vous pour continuer.');

/**
 * Answers in place of the API and remembers what was sent. An address that a test did
 * not expect fails, so that no call goes unnoticed.
 */
export function serve(routes: Record<string, Route>) {
  const sent: Sent[] = [];
  vi.stubGlobal('fetch', async (url: string, init: RequestInit = {}) => {
    const { method = 'GET', headers = {}, body } = init;
    const request: Sent = {
      method,
      url,
      headers: headers as Record<string, string>,
      body: typeof body === 'string' ? JSON.parse(body) : body,
    };
    sent.push(request);
    const route = routes[`${method} ${url}`];
    if (!route) {
      throw new Error(`Unexpected call: ${method} ${url}`);
    }
    const answer = typeof route === 'function' ? route(request) : route;
    return new Response(answer.body === undefined ? null : JSON.stringify(answer.body), {
      status: answer.status,
      headers: answer.location ? { Location: `http://localhost${answer.location}` } : {},
    });
  });
  return {
    sent,
    changes: () => sent.filter(({ method }) => method !== 'GET').map(({ method, url }) => `${method} ${url}`),
  };
}

export const user = (role: Role, passwordTemporary = false): SessionUser => ({
  name: 'Yessine Grati',
  email: 'yessine.grati@etudiant.test',
  role,
  passwordTemporary,
});

export function open(address: string) {
  return render(
    <MemoryRouter initialEntries={[address]}>
      <App />
    </MemoryRouter>,
  );
}

export const step = (values: Partial<Step>): Step => ({
  id: 1,
  position: 1,
  title: 'Conception',
  dueDate: '2026-12-07',
  completionPercent: 0,
  comment: null,
  status: 'TODO',
  validatedAt: null,
  late: false,
  ...values,
});

export const internship = (
  values: Partial<Internship> = {},
  summary: Partial<Internship['summary']> = {},
): Internship => ({
  summary: {
    id: 7,
    title: 'Portail de réservation en ligne',
    studentName: 'Yessine Grati',
    studentNumber: 'GL-2401',
    program: 'Génie logiciel',
    companyName: 'Atelier Numérix',
    supervisorName: 'Leïla Mansour',
    startDate: '2026-11-02',
    endDate: '2027-03-02',
    status: 'IN_PROGRESS',
    progressPercent: 50,
    ...summary,
  },
  description: null,
  studentEmail: 'yessine.grati@etudiant.test',
  companySector: null,
  companyAddress: null,
  companyContact: null,
  companyEmail: null,
  companyPhone: null,
  supervisorEmail: 'leila.mansour@iit.test',
  supervisorDepartment: 'Génie logiciel',
  steps: [],
  meetings: [],
  observations: [],
  deliverables: [],
  ...values,
});
