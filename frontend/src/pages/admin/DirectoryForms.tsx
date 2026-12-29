import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import { api } from '../../api/client';
import type { Account, CompanySummary, FormValues, PasswordState } from '../../api/types';
import { useApi } from '../../api/useApi';
import { Buttons, Field, Problem, useForm } from '../../components/form';
import { ActionButton, Loaded, PageHead } from '../../components/ui';
import * as labels from '../../labels';
import { useNotices } from '../../notices';

interface FieldModel {
  name: string;
  label: string;
  max: number;
  type?: string;
  required?: boolean;
}

/** What differs between a student, a teacher and a company. */
interface Kind {
  source: string;
  list: string;
  listName: string;
  add: string;
  addButton: string;
  edit: string;
  fields: FieldModel[];
  notices: { created: string; updated: string; deleted: string };
  deletion: string;
  linked: string;
}

const FIRST_NAMES: FieldModel[] = [
  { name: 'firstName', label: 'Prénom', max: 100, required: true },
  { name: 'lastName', label: 'Nom', max: 100, required: true },
  { name: 'email', label: 'Email', type: 'email', max: 254, required: true },
];

const PASSWORD_ADVICE = 'Pour lui permettre de se connecter, ouvrez sa fiche et créez un mot de passe provisoire.';

export const STUDENT: Kind = {
  source: '/api/admin/students',
  list: '/admin/etudiants',
  listName: 'Étudiants',
  add: 'Ajouter un étudiant',
  addButton: 'Ajouter l’étudiant',
  edit: 'Modifier un étudiant',
  fields: [
    ...FIRST_NAMES,
    { name: 'studentNumber', label: "Numéro d'étudiant", max: 30, required: true },
    { name: 'program', label: 'Filière', max: 100, required: true },
  ],
  notices: {
    created: `Étudiant ajouté. ${PASSWORD_ADVICE}`,
    updated: 'Étudiant modifié.',
    deleted: 'Étudiant supprimé.',
  },
  deletion: 'Supprimer définitivement cet étudiant ?',
  linked:
    'Cet étudiant a au moins un stage, il ne peut donc pas être supprimé. Vous pouvez désactiver son compte.',
};

export const TEACHER: Kind = {
  source: '/api/admin/teachers',
  list: '/admin/enseignants',
  listName: 'Enseignants',
  add: 'Ajouter un enseignant',
  addButton: 'Ajouter l’enseignant',
  edit: 'Modifier un enseignant',
  fields: [...FIRST_NAMES, { name: 'department', label: 'Département', max: 100, required: true }],
  notices: {
    created: `Enseignant ajouté. ${PASSWORD_ADVICE}`,
    updated: 'Enseignant modifié.',
    deleted: 'Enseignant supprimé.',
  },
  deletion: 'Supprimer définitivement cet enseignant ?',
  linked:
    'Cet enseignant a encadré ou commenté un stage, il ne peut donc pas être supprimé. Vous pouvez désactiver son compte.',
};

export const COMPANY: Kind = {
  source: '/api/admin/companies',
  list: '/admin/entreprises',
  listName: 'Entreprises',
  add: 'Ajouter une entreprise',
  addButton: 'Ajouter l’entreprise',
  edit: 'Modifier une entreprise',
  fields: [
    { name: 'name', label: 'Nom', max: 150, required: true },
    { name: 'sector', label: 'Secteur', max: 100 },
    { name: 'address', label: 'Adresse', max: 255 },
    { name: 'contactName', label: 'Personne à contacter', max: 150 },
    { name: 'contactEmail', label: 'Email du contact', type: 'email', max: 254 },
    { name: 'contactPhone', label: 'Téléphone du contact', type: 'tel', max: 30 },
  ],
  notices: { created: 'Entreprise ajoutée.', updated: 'Entreprise modifiée.', deleted: 'Entreprise supprimée.' },
  deletion: 'Supprimer définitivement cette entreprise ?',
  linked: 'Cette entreprise est liée à au moins un stage, elle ne peut donc pas être supprimée.',
};

export function NewEntry({ kind }: { kind: Kind }) {
  const { leave } = useNotices();
  const empty: FormValues = Object.fromEntries(kind.fields.map(({ name }) => [name, null]));
  return (
    <EntryForm
      kind={kind}
      initial={empty}
      send={async (values) => {
        // A new account is active; a company has no such state
        await api.post(kind.source, kind === COMPANY ? values : { ...values, enabled: true });
        leave(kind.list, kind.notices.created);
      }}
    />
  );
}

/** Account of a student or a teacher, with its password. */
export function EditAccount({ kind }: { kind: Kind }) {
  const { id } = useParams();
  const { leave } = useNotices();
  const request = useApi<Account>(`${kind.source}/${id}`);
  return (
    <Loaded request={request}>
      {({ form: { enabled, ...form }, passwordState, deletable }) => (
        <>
          <EntryForm
            kind={kind}
            id={id}
            initial={form}
            enabled={enabled === true}
            send={async (values) => {
              await api.put(`${kind.source}/${id}`, values);
              leave(kind.list, kind.notices.updated);
            }}
          />
          <Password source={`${kind.source}/${id}`} state={passwordState} reload={request.reload} />
          <Deletion kind={kind} id={id} deletable={deletable} />
        </>
      )}
    </Loaded>
  );
}

export function EditCompany() {
  const { id } = useParams();
  const { leave } = useNotices();
  const request = useApi<FormValues>(`${COMPANY.source}/${id}`);
  const companies = useApi<CompanySummary[]>(COMPANY.source);
  const company = companies.data?.find((candidate) => String(candidate.id) === id);
  return (
    <Loaded request={request}>
      {(initial) => (
        <>
          <EntryForm
            kind={COMPANY}
            id={id}
            initial={initial}
            send={async (values) => {
              await api.put(`${COMPANY.source}/${id}`, values);
              leave(COMPANY.list, COMPANY.notices.updated);
            }}
          />
          {company && <Deletion kind={COMPANY} id={id} deletable={company.totalInternships === 0} />}
        </>
      )}
    </Loaded>
  );
}

function EntryForm({ kind, id, initial, enabled, send }: {
  kind: Kind;
  id?: string;
  initial: FormValues;
  /** Only for the account of an existing person. */
  enabled?: boolean;
  send: (values: FormValues) => Promise<void>;
}) {
  const [active, setActive] = useState(enabled);
  const form = useForm(initial, (values) => send(active === undefined ? values : { ...values, enabled: active }));
  return (
    <>
      <PageHead title={id ? kind.edit : kind.add} trail={<Link to={kind.list}>{kind.listName}</Link>} />
      <section className="card">
        <form className="form" onSubmit={form.submit}>
          <Problem form={form} />
          {kind.fields.map((field) => (
            <Field key={field.name} form={form} {...field} />
          ))}
          {active !== undefined && (
            <label className="check is-wide">
              <input type="checkbox" checked={active} onChange={(event) => setActive(event.target.checked)} />
              Compte actif
            </label>
          )}
          <Buttons form={form} label={id ? 'Enregistrer' : kind.addButton} back={kind.list} />
        </form>
      </section>
    </>
  );
}

/** The temporary password is only in the memory of this page: leaving it is losing it. */
function Password({ source, state, reload }: { source: string; state: PasswordState; reload: () => void }) {
  const [password, setPassword] = useState<string | null>(null);

  useEffect(() => {
    // The link of a password request leads here, once the page is complete
    if (window.location.hash === '#mot-de-passe') {
      document.getElementById('mot-de-passe')?.scrollIntoView();
    }
  }, []);

  return (
    <section className="card card-section" id="mot-de-passe">
      <h2>Mot de passe</h2>
      {password ? (
        <div role="status">
          <p>
            Mot de passe provisoire : <code className="secret">{password}</code>
          </p>
          <p className="muted">
            Transmettez-le maintenant, il ne sera plus affiché. Il devra être remplacé à la première connexion.
          </p>
        </div>
      ) : (
        <>
          <p className="muted">{labels.passwordState[state]}</p>
          <ActionButton
            label="Créer un mot de passe provisoire"
            style="is-quiet"
            question={
              state === 'NONE'
                ? undefined
                : "Remplacer le mot de passe de ce compte ? L'ancien ne fonctionnera plus."
            }
            run={async () => {
              setPassword((await api.postForData<{ password: string }>(`${source}/temporary-password`)).password);
              reload();
            }}
          />
        </>
      )}
    </section>
  );
}

function Deletion({ kind, id, deletable }: { kind: Kind; id?: string; deletable: boolean }) {
  const { leave } = useNotices();
  return (
    <section className="card card-section">
      <h2>Suppression</h2>
      {deletable ? (
        <ActionButton
          label="Supprimer définitivement"
          style="is-danger"
          question={kind.deletion}
          run={async () => {
            await api.remove(`${kind.source}/${id}`);
            leave(kind.list, kind.notices.deleted);
          }}
        />
      ) : (
        <p className="muted">{kind.linked}</p>
      )}
    </section>
  );
}
