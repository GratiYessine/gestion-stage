import type { FormEvent } from 'react';
import { Link, useParams, useSearchParams } from 'react-router';
import { api } from '../../api/client';
import type {
  CompanySummary, FormValues, Internship, InternshipSummary, StudentSummary, TeacherSummary,
} from '../../api/types';
import { useApi } from '../../api/useApi';
import { InternshipTable } from '../../components/InternshipTable';
import { Area, Buttons, Choice, Field, Problem, useForm } from '../../components/form';
import { ActionButton, Icon, Loaded, PageHead } from '../../components/ui';
import * as labels from '../../labels';
import { useNotices } from '../../notices';
import { InternshipView } from '../InternshipView';

const FILTERS = ['q', 'status', 'supervisorId', 'unsupervised'];

/** The filters are in the address, so that a search can be kept or shared. */
export function InternshipList() {
  const [search, setSearch] = useSearchParams();
  const filters = new URLSearchParams([...search].filter(([name, value]) => FILTERS.includes(name) && value));
  const filtered = filters.size > 0;
  const internships = useApi<InternshipSummary[]>(`/api/admin/internships?${filters}`);
  const teachers = useApi<TeacherSummary[]>('/api/admin/teachers');

  function filter(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const entries = [...new FormData(event.currentTarget)].map(([name, value]) => [name, String(value).trim()]);
    setSearch(new URLSearchParams(entries.filter(([, value]) => value)));
  }

  return (
    <>
      <PageHead
        title="Stages"
        subtitle={internships.data && (internships.data.length === 1 ? '1 stage' : `${internships.data.length} stages`)}
      >
        <Link className="button" to="/admin/stages/nouveau">
          <Icon name="plus" />
          Créer un stage
        </Link>
      </PageHead>
      <section className="card" aria-label="Filtres">
        {/* A new key gives the fields the values of the new address */}
        <form className="filters" onSubmit={filter} key={`${filters} ${teachers.data?.length}`}>
          <div className="field">
            <label htmlFor="q">Étudiant, entreprise ou sujet</label>
            <input id="q" name="q" type="search" defaultValue={filters.get('q') ?? ''} />
          </div>
          <div className="field">
            <label htmlFor="status">État</label>
            <select id="status" name="status" defaultValue={filters.get('status') ?? ''}>
              <option value="">Tous</option>
              {Object.entries(labels.internshipStatus).map(([status, label]) => (
                <option key={status} value={status}>
                  {label}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="supervisorId">Encadrant</label>
            <select id="supervisorId" name="supervisorId" defaultValue={filters.get('supervisorId') ?? ''}>
              <option value="">Tous</option>
              {teachers.data?.map((teacher) => (
                <option key={teacher.id} value={teacher.id}>
                  {teacher.name}
                </option>
              ))}
            </select>
          </div>
          <label className="check">
            <input type="checkbox" name="unsupervised" value="true" defaultChecked={filters.has('unsupervised')} />
            Sans encadrant
          </label>
          <button className="button" type="submit">
            <Icon name="search" />
            Filtrer
          </button>
        </form>
      </section>
      <section className="card">
        <div className="card-head">
          <h2>{filtered ? 'Résultats' : 'Tous les stages'}</h2>
          {filtered && <Link to="/admin/stages">Supprimer les filtres</Link>}
        </div>
        {internships.data?.length ? (
          <InternshipTable internships={internships.data} base="/admin/stages" withSupervisor />
        ) : (
          <p className="empty" role="status">
            {internships.error?.message ??
              (!internships.data
                ? 'Chargement…'
                : filtered
                  ? 'Aucun stage ne correspond à ces filtres.'
                  : 'Aucun stage enregistré.')}
          </p>
        )}
      </section>
    </>
  );
}

export function AdminInternship() {
  const { id } = useParams();
  const base = `/admin/stages/${id}`;
  const source = `/api/admin/internships/${id}`;
  const request = useApi<Internship>(source);
  const { show } = useNotices();

  const act = (action: string, notice: string) => async () => {
    await api.post(`${source}/${action}`);
    show(notice);
    request.reload();
  };

  return (
    <Loaded request={request}>
      {(internship) => {
        const { status, supervisorName } = internship.summary;
        const { steps } = internship;
        const current = status === 'PLANNED' || status === 'IN_PROGRESS';
        const completable = status === 'IN_PROGRESS' && steps.length > 0 && steps.every((step) => step.validatedAt);
        return (
          <InternshipView
            internship={internship}
            role="ADMIN"
            base={base}
            source={source}
            reload={request.reload}
            actions={
              current && (
                <>
                  <Link className="button is-quiet" to={`${base}/modifier`}>
                    Modifier
                  </Link>
                  {status === 'PLANNED' && supervisorName && (
                    <ActionButton label="Démarrer le stage" run={act('start', 'Stage démarré.')} />
                  )}
                  {completable && (
                    <ActionButton
                      label="Terminer le stage"
                      question="Terminer ce stage ? Il ne sera plus modifiable."
                      run={act('complete', 'Stage terminé.')}
                    />
                  )}
                  <ActionButton
                    label="Annuler le stage"
                    style="is-danger"
                    question="Annuler ce stage ? Il ne sera plus modifiable."
                    run={act('cancel', 'Stage annulé.')}
                  />
                </>
              )
            }
            assignment={
              current && (
                <Assignment
                  // The choice starts again after each assignment
                  key={supervisorName}
                  supervisor={supervisorName}
                  source={source}
                  reload={request.reload}
                />
              )
            }
          />
        );
      }}
    </Loaded>
  );
}

function Assignment({ supervisor, source, reload }: { supervisor: string | null; source: string; reload: () => void }) {
  const teachers = useApi<TeacherSummary[]>('/api/admin/teachers?active=true');
  const { show } = useNotices();
  const form = useForm({ supervisorId: '' }, async ({ supervisorId }) => {
    await api.put(`${source}/supervisor`, { supervisorId: Number(supervisorId) });
    show('Encadrant affecté.');
    reload();
  });
  return (
    <form className="assign" onSubmit={form.submit}>
      <Problem form={form} />
      {teachers.error && <p className="field-error">{teachers.error.message}</p>}
      <Choice
        form={form}
        name="supervisorId"
        label={supervisor ? 'Changer d’encadrant' : 'Affecter un enseignant'}
        empty="Choisir un enseignant"
        options={(teachers.data ?? [])
          .filter((teacher) => teacher.name !== supervisor)
          .map((teacher) => ({ value: teacher.id, label: `${teacher.name}, ${teacher.department}` }))}
        required
      />
      <button className="button is-quiet" type="submit" disabled={form.sending}>
        Affecter
      </button>
    </form>
  );
}

const NEW_INTERNSHIP: FormValues = {
  studentId: null, companyId: null, supervisorId: null, title: null, description: null, startDate: null, endDate: null,
};

export function NewInternship() {
  return <InternshipForm initial={NEW_INTERNSHIP} />;
}

export function EditInternship() {
  const { id } = useParams();
  const internship = useApi<Internship>(`/api/admin/internships/${id}`);
  const values = useApi<FormValues>(`/api/admin/internships/${id}/form`);
  return (
    <Loaded request={internship}>
      {({ summary }) => (
        <Loaded request={values}>
          {(initial) => <InternshipForm id={id} studentName={summary.studentName} initial={initial} />}
        </Loaded>
      )}
    </Loaded>
  );
}

interface InternshipFormProps {
  id?: string;
  studentName?: string;
  initial: FormValues;
}

/** Shown once its lists are there: a choice cannot be made, or kept, in an empty list. */
function InternshipForm(props: InternshipFormProps) {
  const students = useApi<StudentSummary[]>('/api/admin/students?toPlace=true');
  const companies = useApi<CompanySummary[]>('/api/admin/companies');
  const teachers = useApi<TeacherSummary[]>('/api/admin/teachers?active=true');
  return (
    <Loaded request={students}>
      {(toPlace) => (
        <Loaded request={companies}>
          {(hosts) => (
            <Loaded request={teachers}>
              {(supervisors) => <InternshipFields {...props} {...{ toPlace, hosts, supervisors }} />}
            </Loaded>
          )}
        </Loaded>
      )}
    </Loaded>
  );
}

function InternshipFields({ id, studentName, initial, toPlace, hosts, supervisors }: InternshipFormProps & {
  toPlace: StudentSummary[];
  hosts: CompanySummary[];
  supervisors: TeacherSummary[];
}) {
  const { leave } = useNotices();
  const back = id ? `/admin/stages/${id}` : '/admin/stages';
  const form = useForm(initial, async (values) => {
    if (id) {
      await api.put(`/api/admin/internships/${id}`, values);
      leave(back, 'Stage modifié.');
    } else {
      leave(`/admin/stages/${await api.post('/api/admin/internships', values)}`, 'Stage créé.');
    }
  });
  return (
    <>
      <PageHead
        title={id ? 'Modifier le stage' : 'Créer un stage'}
        trail={<Link to={back}>{studentName ?? 'Stages'}</Link>}
      />
      <section className="card">
        <form className="form" onSubmit={form.submit}>
          <Problem form={form} />
          {/* The student and the supervisor do not change here */}
          {!id && (
            <Choice
              form={form}
              name="studentId"
              label="Étudiant"
              empty="Choisir un étudiant sans stage actuel"
              options={toPlace.map((student) => ({
                value: student.id,
                label: `${student.name} (${student.studentNumber})`,
              }))}
              required
            />
          )}
          <Choice
            form={form}
            name="companyId"
            label="Entreprise d'accueil"
            empty="Choisir une entreprise"
            options={hosts.map((company) => ({ value: company.id, label: company.name }))}
            required
          />
          <Field form={form} name="title" label="Sujet du stage" max={200} wide required />
          <Field form={form} name="startDate" label="Date de début" type="date" required />
          <Field form={form} name="endDate" label="Date de fin" type="date" required />
          {!id && (
            <Choice
              form={form}
              name="supervisorId"
              label="Encadrant"
              empty="À affecter plus tard"
              options={supervisors.map((teacher) => ({
                value: teacher.id,
                label: `${teacher.name}, ${teacher.department}`,
              }))}
            />
          )}
          <Area form={form} name="description" label="Description" max={5000} />
          <Buttons form={form} label={id ? 'Enregistrer' : 'Créer le stage'} back={back} />
        </form>
      </section>
    </>
  );
}
