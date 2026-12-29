import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { created, done, internship, ok, open, refused, serve, step, user } from './server';

const steps = [
  step({ id: 1, position: 1, title: 'Conception', completionPercent: 100, status: 'VALIDATED', validatedAt: '2026-12-08T10:00' }),
  step({ id: 2, position: 2, title: 'Développement', completionPercent: 100, status: 'DONE' }),
  step({ id: 3, position: 3, title: 'Tests', completionPercent: 0, status: 'TODO' }),
];

describe('student', () => {
  const routes = {
    'GET /api/session': ok(user('STUDENT')),
    'GET /api/student/internship': ok(internship({ steps })),
  };

  it('sees the sections once, in the menu', async () => {
    serve(routes);
    open('/etudiant');
    expect(await screen.findByRole('heading', { name: 'Étapes validées : 1 sur 3' })).toBeTruthy();
    expect(screen.queryByRole('navigation', { name: 'Sections du stage' })).toBeNull();
    // A validated step is closed
    expect(screen.queryByRole('link', { name: 'Déclarer mon avancement : Conception' })).toBeNull();
    expect(screen.getByRole('link', { name: 'Déclarer mon avancement : Tests' })).toBeTruthy();
  });

  it('declares progress as a number and reads the result on the next page', async () => {
    const { sent } = serve({ ...routes, 'PUT /api/student/steps/3/progress': done });
    open('/etudiant/etapes/3');
    const percent = await screen.findByLabelText('Avancement en %');
    await userEvent.clear(percent);
    await userEvent.type(percent, '40');
    await userEvent.click(screen.getByRole('button', { name: 'Enregistrer mon avancement' }));

    expect(await screen.findByText('Avancement enregistré.')).toBeTruthy();
    expect(sent.find(({ method }) => method === 'PUT')?.body).toEqual({ completionPercent: 40, comment: null });
  });

  const pdf = new File(['%PDF-'], 'rapport.pdf', { type: 'application/pdf' });

  it('sends the file after the deliverable', async () => {
    const { changes, sent } = serve({
      ...routes,
      'POST /api/student/deliverables': created('/api/student/deliverables/9'),
      'PUT /api/student/deliverables/9/file': done,
    });
    open('/etudiant/livrables/nouveau');
    await userEvent.type(await screen.findByLabelText('Titre'), 'Rapport');
    await userEvent.upload(screen.getByLabelText('Fichier PDF ou Excel (facultatif)'), pdf);
    await userEvent.click(screen.getByRole('button', { name: 'Déposer le livrable' }));

    expect(await screen.findByText('Livrable déposé.')).toBeTruthy();
    expect(changes()).toEqual(['POST /api/student/deliverables', 'PUT /api/student/deliverables/9/file']);
    expect((sent.find(({ method }) => method === 'PUT')?.body as FormData).get('file')).toBeInstanceOf(File);
  });

  it('continues with the same deliverable when only its file is refused', async () => {
    const deliverable = { id: 9, title: 'Rapport', description: null, url: null, file: null, submittedAt: '2026-12-29T10:00' };
    const { changes } = serve({
      ...routes,
      'GET /api/student/internship': ok(internship({ deliverables: [deliverable] })),
      'GET /api/student/deliverables/9': ok({ title: 'Rapport', description: null, url: null }),
      'POST /api/student/deliverables': created('/api/student/deliverables/9'),
      'PUT /api/student/deliverables/9/file': refused(409, 'FILE_NOT_RECOGNIZED', "Ce fichier n'est pas un PDF."),
    });
    open('/etudiant/livrables/nouveau');
    await userEvent.type(await screen.findByLabelText('Titre'), 'Rapport');
    await userEvent.upload(screen.getByLabelText('Fichier PDF ou Excel (facultatif)'), pdf);
    await userEvent.click(screen.getByRole('button', { name: 'Déposer le livrable' }));

    expect(await screen.findByRole('heading', { name: 'Modifier le livrable' })).toBeTruthy();
    expect(screen.getByRole('alert').textContent).toContain("sans son fichier. Ce fichier n'est pas un PDF.");
    expect(changes().filter((change) => change.startsWith('POST'))).toHaveLength(1);
  });

  it('is told when no internship exists yet', async () => {
    serve({ ...routes, 'GET /api/student/internship': refused(404, 'NOT_FOUND', 'Cet élément est introuvable.') });
    open('/etudiant');
    expect(await screen.findByText(/Aucun stage n'est encore enregistré pour vous/)).toBeTruthy();
  });
});

describe('teacher', () => {
  it('validates only a complete step, after a confirmation', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValue(true);
    const { changes } = serve({
      'GET /api/session': ok(user('TEACHER')),
      'GET /api/teacher/internships/7': ok(internship({ steps })),
      'POST /api/teacher/internships/7/steps/2/validate': done,
    });
    open('/enseignant/stages/7');
    const validate = await screen.findByRole('button', { name: 'Valider l’étape : Développement' });
    expect(screen.getAllByRole('button', { name: /^Valider/ })).toHaveLength(1);
    expect(screen.getAllByRole('button', { name: /^Supprimer/ })).toHaveLength(1);

    await userEvent.click(validate);
    expect(changes()).toEqual([]);
    await userEvent.click(validate);
    expect(await screen.findByText('Étape validée.')).toBeTruthy();
    expect(confirm).toHaveBeenCalledTimes(2);
    expect(changes()).toEqual(['POST /api/teacher/internships/7/steps/2/validate']);
  });
});

describe('administrator', () => {
  const session = { 'GET /api/session': ok(user('ADMIN')) };
  const teacher = { id: 2, name: 'Leïla Mansour', email: 'l@iit.test', department: 'Génie logiciel', enabled: true, currentInternships: 1 };

  it('starts an internship only once it has a supervisor', async () => {
    let supervisorName: string | null = null;
    const { sent } = serve({
      ...session,
      'GET /api/admin/internships/7': () => ok(internship({}, { status: 'PLANNED', supervisorName })),
      'GET /api/admin/teachers?active=true': ok([teacher]),
      'PUT /api/admin/internships/7/supervisor': () => {
        supervisorName = teacher.name;
        return done;
      },
    });
    open('/admin/stages/7');
    const choice = await screen.findByLabelText('Affecter un enseignant');
    expect(screen.queryByRole('button', { name: 'Démarrer le stage' })).toBeNull();

    await userEvent.selectOptions(choice, await screen.findByRole('option', { name: 'Leïla Mansour, Génie logiciel' }));
    await userEvent.click(screen.getByRole('button', { name: 'Affecter' }));
    expect(await screen.findByRole('button', { name: 'Démarrer le stage' })).toBeTruthy();
    expect(sent.find(({ method }) => method === 'PUT')?.body).toEqual({ supervisorId: 2 });
  });

  it('shows why an action was refused', async () => {
    serve({
      ...session,
      'GET /api/admin/internships/7': ok(internship({}, { status: 'PLANNED' })),
      'GET /api/admin/teachers?active=true': ok([]),
      'POST /api/admin/internships/7/start': refused(409, 'SUPERVISOR_REQUIRED', 'Affectez un encadrant.'),
    });
    open('/admin/stages/7');
    await userEvent.click(await screen.findByRole('button', { name: 'Démarrer le stage' }));
    expect((await screen.findByRole('alert')).textContent).toBe('Affectez un encadrant.');
  });

  it('corrects a refused form without typing everything again', async () => {
    let attempts = 0;
    const { sent } = serve({
      ...session,
      'POST /api/admin/students': () =>
        ++attempts === 1
          ? refused(400, 'INVALID_FIELDS', 'Corrigez les champs signalés.', { email: ['Saisissez une adresse email valide.'] })
          : created('/api/admin/students/30'),
      'GET /api/admin/students': ok([]),
    });
    open('/admin/etudiants/nouveau');
    const type = async (label: string, text: string) => userEvent.type(await screen.findByLabelText(label), text);
    await type('Prénom', 'Zied');
    await type('Nom', 'Trabelsi');
    await type('Email', 'zied@etudiant.test');
    await type("Numéro d'étudiant", 'GL-2500');
    await type('Filière', 'Génie logiciel');
    await userEvent.click(screen.getByRole('button', { name: 'Ajouter l’étudiant' }));

    expect(await screen.findByText('Saisissez une adresse email valide.')).toBeTruthy();
    expect(screen.getByLabelText('Email').getAttribute('aria-invalid')).toBe('true');
    expect((screen.getByLabelText('Prénom') as HTMLInputElement).value).toBe('Zied');

    await userEvent.click(screen.getByRole('button', { name: 'Ajouter l’étudiant' }));
    expect(await screen.findByText(/Étudiant ajouté/)).toBeTruthy();
    expect(sent.at(-2)?.body).toMatchObject({ firstName: 'Zied', studentNumber: 'GL-2500', enabled: true });
  });

  it('opens the form of an internship only with its lists, and explains when one is missing', async () => {
    const form = { studentId: 4, companyId: 3, supervisorId: 2, title: 'Portail', description: null, startDate: '2026-11-02', endDate: '2027-03-02' };
    let answers = false;
    const { sent } = serve({
      ...session,
      'GET /api/admin/internships/7': ok(internship()),
      'GET /api/admin/internships/7/form': ok(form),
      'GET /api/admin/students?toPlace=true': ok([]),
      'GET /api/admin/teachers?active=true': ok([teacher]),
      'GET /api/admin/companies': () =>
        answers ? ok([{ id: 3, name: 'Atelier Numérix' }]) : refused(500, 'ERROR', 'Une erreur est survenue.'),
      'PUT /api/admin/internships/7': done,
    });
    open('/admin/stages/7/modifier');
    expect((await screen.findByRole('alert')).textContent).toBe('Une erreur est survenue.');
    expect(screen.queryByRole('button', { name: 'Enregistrer' })).toBeNull();

    answers = true;
    await userEvent.click(screen.getByRole('button', { name: 'Réessayer' }));
    expect(((await screen.findByLabelText("Entreprise d'accueil")) as HTMLSelectElement).value).toBe('3');
    expect(screen.queryByLabelText('Étudiant')).toBeNull();
    await userEvent.click(screen.getByRole('button', { name: 'Enregistrer' }));
    expect(await screen.findByText('Stage modifié.')).toBeTruthy();
    // Identifiers go back as they came, and an empty text as no value
    expect(sent.find(({ method }) => method === 'PUT')?.body).toEqual({ ...form, studentId: '4', companyId: '3', supervisorId: '2' });
  });

  it('keeps the filters of the list in the address', async () => {
    const { sent } = serve({
      ...session,
      'GET /api/admin/teachers': ok([teacher]),
      'GET /api/admin/internships?status=PLANNED': ok([internship().summary]),
      'GET /api/admin/internships?q=numerix&status=PLANNED&unsupervised=true': ok([]),
    });
    open('/admin/stages?status=PLANNED');
    expect(await screen.findByRole('link', { name: 'Yessine Grati' })).toBeTruthy();
    await screen.findByRole('option', { name: 'Leïla Mansour' });

    fireEvent.change(screen.getByLabelText('Étudiant, entreprise ou sujet'), { target: { value: ' numerix ' } });
    await userEvent.click(screen.getByLabelText('Sans encadrant'));
    await userEvent.click(screen.getByRole('button', { name: 'Filtrer' }));
    expect(await screen.findByText('Aucun stage ne correspond à ces filtres.')).toBeTruthy();
    await waitFor(() => expect(sent.at(-1)?.url).toContain('q=numerix'));
  });

  it('reads a temporary password once and dismisses a request', async () => {
    const request = { userId: 6, name: 'Omar Jaziri', email: 'omar@etudiant.test', role: 'STUDENT', requestedAt: '2026-12-29T19:23' };
    let requests = [request];
    const { changes } = serve({
      ...session,
      'GET /api/admin/dashboard': () =>
        ok({
          inProgress: 0, planned: 0, unsupervised: 0, lateSteps: 0, total: 0, byStatus: [], byProgram: [], attention: [],
          current: [], passwordRequests: requests,
        }),
      'DELETE /api/admin/password-requests/6': () => {
        requests = [];
        return done;
      },
      'GET /api/admin/students/6': ok({
        form: { firstName: 'Omar', lastName: 'Jaziri', email: 'omar@etudiant.test', studentNumber: 'GL-2407', program: 'GL', enabled: true },
        passwordState: 'NONE',
        deletable: false,
      }),
      'POST /api/admin/students/6/temporary-password': ok({ password: 'abcd-efgh-jkmn-pqrs' }),
    });
    const page = open('/admin/etudiants/6');
    await userEvent.click(await screen.findByRole('button', { name: 'Créer un mot de passe provisoire' }));
    expect(await screen.findByText('abcd-efgh-jkmn-pqrs')).toBeTruthy();
    page.unmount();

    open('/admin');
    const card = (await screen.findByRole('heading', { name: 'Mots de passe oubliés' })).closest('section')!;
    expect(within(card).getByRole('link', { name: 'Omar Jaziri' }).getAttribute('href')).toBe('/admin/etudiants/6#mot-de-passe');
    await userEvent.click(within(card).getByRole('button', { name: 'Ignorer : Omar Jaziri' }));
    await waitFor(() => expect(screen.queryByText('Mots de passe oubliés')).toBeNull());
    expect(changes()).toHaveLength(2);
  });
});
