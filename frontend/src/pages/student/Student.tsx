import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { api, ApiError } from '../../api/client';
import type { Deliverable, FormValues, Internship, Step } from '../../api/types';
import { useApi } from '../../api/useApi';
import { Area, Buttons, Field, Problem, useForm } from '../../components/form';
import { Loaded, PageHead } from '../../components/ui';
import { fileSize } from '../../format';
import { useNotices } from '../../notices';
import { InternshipView } from '../InternshipView';

const SOURCE = '/api/student';

const useMyInternship = () => useApi<Internship>(`${SOURCE}/internship`);

export function MyInternship() {
  const request = useMyInternship();
  if (request.error?.status === 404) {
    return (
      <PageHead
        title="Mon stage"
        subtitle="Aucun stage n'est encore enregistré pour vous. Il apparaîtra ici dès que l'administration l'aura créé."
      />
    );
  }
  return (
    <Loaded request={request}>
      {(internship) => (
        <InternshipView
          internship={internship}
          role="STUDENT"
          base="/etudiant"
          source={SOURCE}
          reload={request.reload}
        />
      )}
    </Loaded>
  );
}

const Missing = () => (
  <PageHead title="Page introuvable" subtitle="Cet élément ne fait pas partie de votre stage." />
);

export function ProgressPage() {
  const { id } = useParams();
  return (
    <Loaded request={useMyInternship()}>
      {({ steps }) => {
        const step = steps.find((candidate) => String(candidate.id) === id);
        return step ? <ProgressForm step={step} /> : <Missing />;
      }}
    </Loaded>
  );
}

function ProgressForm({ step }: { step: Step }) {
  const { leave } = useNotices();
  const initial = { completionPercent: step.completionPercent, comment: step.comment };
  const form = useForm(initial, async ({ completionPercent, comment }) => {
    await api.put(`${SOURCE}/steps/${step.id}/progress`, {
      completionPercent: completionPercent === null ? null : Number(completionPercent),
      comment,
    });
    leave('/etudiant', 'Avancement enregistré.');
  });
  return (
    <>
      <PageHead title="Déclarer mon avancement" subtitle={step.title} trail={<Link to="/etudiant">Étapes</Link>} />
      <section className="card">
        <form className="form" onSubmit={form.submit}>
          <Problem form={form} />
          <Field
            form={form}
            name="completionPercent"
            label="Avancement en %"
            type="number"
            min={0}
            maxValue={100}
            hint="À 100 %, l'étape est proposée à la validation de l'encadrant."
            required
          />
          <Area form={form} name="comment" label="Commentaire" max={5000} />
          <Buttons form={form} label="Enregistrer mon avancement" back="/etudiant" />
        </form>
      </section>
    </>
  );
}

export function NewDeliverable() {
  return <DeliverableForm initial={{ title: null, url: null, description: null }} />;
}

export function EditDeliverable() {
  const { id } = useParams();
  const internship = useMyInternship();
  const values = useApi<FormValues>(`${SOURCE}/deliverables/${id}`);
  return (
    <Loaded request={internship}>
      {({ deliverables }) => (
        <Loaded request={values}>
          {(initial) => (
            <DeliverableForm
              initial={initial}
              current={deliverables.find((deliverable) => String(deliverable.id) === id)}
            />
          )}
        </Loaded>
      )}
    </Loaded>
  );
}

const LIST = '/etudiant?onglet=livrables';

/** Same limit as FileFormat.MAX_SIZE, checked again by the server. */
const MAX_SIZE = 10 * 1024 * 1024;

function DeliverableForm({ initial, current }: { initial: FormValues; current?: Deliverable }) {
  const { leave } = useNotices();
  const [file, setFile] = useState<File | null>(null);
  const [removal, setRemoval] = useState(false);

  const form = useForm(initial, async (values) => {
    let id: number | string | undefined = current?.id;
    if (current) {
      await api.put(`${SOURCE}/deliverables/${id}`, values);
    } else {
      id = await api.post(`${SOURCE}/deliverables`, values);
    }
    try {
      if (file) {
        await api.putFile(`${SOURCE}/deliverables/${id}/file`, file);
      } else if (removal) {
        await api.remove(`${SOURCE}/deliverables/${id}/file`);
      }
    } catch (error) {
      if (current || !(error instanceof ApiError)) {
        throw error;
      }
      // Sending the form again would create a second deliverable: go on with the one that exists
      leave(`/etudiant/livrables/${id}`, `Le livrable est déposé, mais sans son fichier. ${error.message}`, 'critical');
      return;
    }
    leave(LIST, current ? 'Livrable modifié.' : 'Livrable déposé.');
  });

  return (
    <>
      <PageHead
        title={current ? 'Modifier le livrable' : 'Déposer un livrable'}
        subtitle="Ajoutez un lien, un fichier PDF ou Excel, ou les deux."
        trail={<Link to={LIST}>Livrables</Link>}
      />
      <section className="card">
        <form className="form" onSubmit={form.submit}>
          <Problem form={form} />
          <Field form={form} name="title" label="Titre" max={200} required />
          <Field form={form} name="url" label="Lien" type="url" max={2048} />
          <div className="field is-wide">
            <label htmlFor="file">
              {current?.file ? 'Remplacer le fichier (facultatif)' : 'Fichier PDF ou Excel (facultatif)'}
            </label>
            <input
              id="file"
              type="file"
              accept=".pdf,.xlsx,.xls"
              aria-describedby="file-hint"
              onChange={({ target }) => {
                const chosen = target.files?.[0] ?? null;
                target.setCustomValidity(
                  chosen && chosen.size > MAX_SIZE
                    ? 'Ce fichier dépasse 10 Mo. Choisissez-en un plus petit, ou déposez un lien.'
                    : '',
                );
                target.reportValidity();
                setFile(chosen);
              }}
            />
            <p className="hint" id="file-hint">
              PDF, .xlsx ou .xls, 10 Mo au maximum.
            </p>
            {current?.file && (
              <>
                <p className="attachment">
                  Fichier actuel :{' '}
                  <a className="link" href={`${SOURCE}/deliverables/${current.id}/file`}>
                    {current.file.name}
                  </a>{' '}
                  <span className="muted">{fileSize(current.file.size)}</span>
                </p>
                <label className="check">
                  <input type="checkbox" checked={removal} onChange={(event) => setRemoval(event.target.checked)} />
                  Retirer ce fichier du livrable
                </label>
              </>
            )}
          </div>
          <Area form={form} name="description" label="Description" max={5000} />
          <Buttons form={form} label={current ? 'Enregistrer' : 'Déposer le livrable'} back={LIST} />
        </form>
      </section>
    </>
  );
}
