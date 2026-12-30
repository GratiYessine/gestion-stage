import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { done, internship, NO_SESSION, ok, open, refused, serve, user } from './server';

const logIn = async (password = 'mon mot de passe') => {
  await userEvent.type(await screen.findByLabelText('Email'), 'yessine.grati@etudiant.test');
  await userEvent.type(screen.getByLabelText('Mot de passe'), password);
  await userEvent.click(screen.getByRole('button', { name: 'Se connecter' }));
};

/** A server where nobody is logged in until the login succeeds. */
function closedServer(role: 'ADMIN' | 'STUDENT', routes = {}) {
  let loggedIn = false;
  return serve({
    'GET /api/session': () => (loggedIn ? ok(user(role)) : NO_SESSION),
    'POST /api/session': ({ body }) => {
      loggedIn = String(body).includes('mon+mot');
      return loggedIn ? done : refused(401, 'BAD_CREDENTIALS', 'Email ou mot de passe incorrect, ou compte désactivé.');
    },
    ...routes,
  });
}

describe('login', () => {
  it('explains a refusal, then opens the page that was asked for', async () => {
    closedServer('STUDENT', { 'GET /api/student/internship': ok(internship()) });
    open('/etudiant?onglet=observations');

    await logIn('faux');
    expect((await screen.findByRole('alert')).textContent).toContain('Email ou mot de passe incorrect');

    await userEvent.clear(screen.getByLabelText('Email'));
    await userEvent.clear(screen.getByLabelText('Mot de passe'));
    await logIn();
    expect(await screen.findByText('Aucune observation pour le moment.')).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Observations' }).getAttribute('aria-current')).toBe('page');
  });

  it('opens their own space when the page asked for belongs to another role', async () => {
    closedServer('STUDENT', { 'GET /api/student/internship': ok(internship()) });
    open('/admin/stages');
    await logIn();
    expect(await screen.findByRole('heading', { name: 'Portail de réservation en ligne' })).toBeTruthy();
  });

  it('reports a forgotten password', async () => {
    const { sent } = serve({ 'GET /api/session': NO_SESSION, 'POST /api/password-requests': done });
    open('/connexion');
    await userEvent.click(await screen.findByRole('link', { name: 'Mot de passe oublié ?' }));
    await userEvent.type(screen.getByLabelText('Email'), 'omar@etudiant.test');
    await userEvent.click(screen.getByRole('button', { name: 'Envoyer la demande' }));

    expect((await screen.findByRole('status')).textContent).toContain('Demande envoyée.');
    expect(sent.at(-1)?.body).toEqual({ email: 'omar@etudiant.test' });
  });
});

describe('session', () => {
  it('explains the wait when the server is still starting', async () => {
    vi.stubGlobal('fetch', () => new Promise(() => {}));
    open('/etudiant');

    expect(await screen.findByText(/Le serveur démarre/)).toBeTruthy();
  });

  it('does not show the space of another role', async () => {
    const { sent } = serve({ 'GET /api/session': ok(user('STUDENT')) });
    open('/admin');
    expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeTruthy();
    expect(sent.some(({ url }) => url.startsWith('/api/admin'))).toBe(false);
  });

  it('leads back to the login when the server has ended it', async () => {
    serve({ 'GET /api/session': ok(user('STUDENT')), 'GET /api/student/internship': NO_SESSION });
    open('/etudiant');
    expect(await screen.findByText('Votre session est terminée. Connectez-vous de nouveau.')).toBeTruthy();
  });

  it('ends with the logout', async () => {
    const { changes } = serve({
      'GET /api/session': ok(user('STUDENT')),
      'GET /api/student/internship': ok(internship()),
      'DELETE /api/session': done,
    });
    open('/etudiant');
    await userEvent.click(await screen.findByRole('button', { name: 'Se déconnecter' }));
    expect(await screen.findByText('Vous êtes déconnecté.')).toBeTruthy();
    expect(changes()).toEqual(['DELETE /api/session']);
  });

  it('opens nothing before a temporary password is replaced', async () => {
    serve({
      'GET /api/session': ok(user('STUDENT', true)),
      'PUT /api/password': ({ body }) =>
        (body as { confirmation: string }).confirmation === ' une phrase à moi '
          ? done
          : refused(400, 'INVALID_FIELDS', 'Corrigez les champs signalés.', {
              confirmationIdentical: ['Les deux nouveaux mots de passe sont différents.'],
            }),
    });
    open('/etudiant');
    expect(await screen.findByRole('heading', { name: 'Choisissez votre mot de passe' })).toBeTruthy();
    expect(screen.queryByRole('navigation', { name: 'Menu principal' })).toBeNull();

    await userEvent.type(screen.getByLabelText('Mot de passe actuel'), 'provisoire');
    await userEvent.type(screen.getByLabelText('Nouveau mot de passe'), ' une phrase à moi ');
    const again = screen.getByLabelText('Nouveau mot de passe, encore une fois');
    await userEvent.type(again, 'autre');
    await userEvent.click(screen.getByRole('button', { name: 'Changer le mot de passe' }));
    // The rule has its own name in the API: its reason is shown under the field to correct
    expect(await screen.findByText('Les deux nouveaux mots de passe sont différents.')).toBeTruthy();
    expect(again.getAttribute('aria-describedby')).toBe('confirmation-error');

    await userEvent.clear(again);
    await userEvent.type(again, ' une phrase à moi ');
    await userEvent.click(screen.getByRole('button', { name: 'Changer le mot de passe' }));
    expect(await screen.findByText('Mot de passe modifié. Connectez-vous avec le nouveau.')).toBeTruthy();
  });
});
