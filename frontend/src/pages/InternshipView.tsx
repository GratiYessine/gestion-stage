import type { ReactNode } from 'react';
import { Link, useSearchParams } from 'react-router';
import { api } from '../api/client';
import type { Internship, Role } from '../api/types';
import {
  ActionButton, Avatar, Day, Icon, InternshipStatusLabel, MeetingStatusLabel, PageHead, Status, stepLook,
} from '../components/ui';
import { fileSize, fullDate, longDate, shortDate, time } from '../format';
import * as labels from '../labels';
import { useNotices } from '../notices';

interface ViewProps {
  internship: Internship;
  role: Role;
  /** Address of this internship in the application, then in the API. */
  base: string;
  source: string;
  reload: () => void;
  /** Buttons that change the internship itself. */
  actions?: ReactNode;
  /** Shown under the supervisor. */
  assignment?: ReactNode;
}

const TABS = ['etapes', 'reunions', 'observations', 'livrables'] as const;

/**
 * An internship, for the three roles. The buttons follow the rules of the server, which
 * checks them again: a button shown by mistake would only bring a refusal.
 */
export function InternshipView(view: ViewProps) {
  const { internship, role, base, actions, assignment } = view;
  const { summary, steps } = internship;
  const [search] = useSearchParams();
  const tab = TABS.find((name) => name === search.get('onglet')) ?? 'etapes';
  const Section = { etapes: Steps, reunions: Meetings, observations: Observations, livrables: Deliverables }[tab];
  const names = {
    etapes: 'Étapes',
    reunions: `Réunions (${internship.meetings.length})`,
    observations: `Observations (${internship.observations.length})`,
    livrables: `Livrables (${internship.deliverables.length})`,
  };

  return (
    <>
      <PageHead
        title={summary.title}
        trail={
          role !== 'STUDENT' && (
            <>
              {role === 'ADMIN' ? (
                <Link to="/admin/stages">Stages</Link>
              ) : (
                <Link to="/enseignant/etudiants">Mes étudiants</Link>
              )}
              <span className="muted"> / {summary.studentName}</span>
            </>
          )
        }
      >
        <div className="actions">
          <InternshipStatusLabel status={summary.status} />
          {actions}
        </div>
      </PageHead>
      {steps.length > 0 && <Journey internship={internship} />}
      <div className="columns">
        <section className="card" aria-label="Suivi du stage">
          {/* The menu of the student already lists these sections */}
          {role !== 'STUDENT' && (
            <nav className="tabs" aria-label="Sections du stage">
              {TABS.map((name) => (
                <Link
                  key={name}
                  to={name === 'etapes' ? base : `${base}?onglet=${name}`}
                  aria-current={name === tab ? 'page' : undefined}
                >
                  {names[name]}
                </Link>
              ))}
            </nav>
          )}
          <Section {...view} />
        </section>
        <Facts internship={internship} assignment={assignment} />
      </div>
    </>
  );
}

function Journey({ internship: { summary, steps } }: { internship: Internship }) {
  const validated = steps.filter((step) => step.validatedAt).length;
  return (
    <section className="journey" aria-label="Avancement du stage">
      <div className="journey-head">
        <h2>
          Étapes validées : {validated} sur {steps.length}
        </h2>
        <span>Avancement moyen : {summary.progressPercent} %</span>
      </div>
      <ol className="track">
        {steps.map((step) => {
          const { tone, label } = stepLook(step);
          return (
            <li key={step.id} className={tone}>
              <span className="node" aria-hidden="true" style={{ '--done': `${step.completionPercent}%` } as object}>
                <span>
                  {step.status === 'VALIDATED' ? (
                    <Icon name="check" />
                  ) : step.status === 'DONE' ? (
                    <Icon name="clock" />
                  ) : (
                    step.position
                  )}
                </span>
              </span>
              <strong>
                {step.position}. {step.title}
              </strong>
              <span className="state">
                {label}, {step.completionPercent} %
              </span>
            </li>
          );
        })}
      </ol>
    </section>
  );
}

function Toolbar({ to, label }: { to: string; label: string }) {
  return (
    <div className="toolbar">
      <Link className="button" to={to}>
        <Icon name="plus" />
        {label}
      </Link>
    </div>
  );
}

const isCurrent = ({ summary: { status } }: Internship) => status === 'PLANNED' || status === 'IN_PROGRESS';
const isInProgress = ({ summary: { status } }: Internship) => status === 'IN_PROGRESS';

function Steps({ internship, role, base, source, reload }: ViewProps) {
  const { show } = useNotices();
  const editable = role === 'TEACHER' && isCurrent(internship);
  return (
    <>
      {editable && <Toolbar to={`${base}/etapes/nouveau`} label="Ajouter une étape" />}
      {internship.steps.length === 0 && <p className="empty">Aucune étape définie pour ce stage.</p>}
      {internship.steps.length > 0 && (
        <ol className="rows">
          {internship.steps.map((step) => (
            <li key={step.id}>
              <div className="row-top">
                <h3>
                  {step.position}. {step.title}
                </h3>
                <Status {...stepLook(step)} />
              </div>
              {step.comment && <p>{step.comment}</p>}
              <p className="muted">
                {[
                  step.dueDate && `Échéance : ${longDate(step.dueDate)}`,
                  step.validatedAt && `validée le ${longDate(step.validatedAt)}`,
                ]
                  .filter(Boolean)
                  .join(', ')}
              </p>
              {!step.validatedAt && role === 'STUDENT' && isInProgress(internship) && (
                <div className="row-actions">
                  <Link
                    className="button is-small is-quiet"
                    to={`/etudiant/etapes/${step.id}`}
                    aria-label={`Déclarer mon avancement : ${step.title}`}
                  >
                    Déclarer mon avancement
                  </Link>
                </div>
              )}
              {!step.validatedAt && editable && (
                <div className="row-actions">
                  {step.status === 'DONE' && isInProgress(internship) && (
                    <ActionButton
                      label="Valider l’étape"
                      about={step.title}
                      style="is-small"
                      question="Valider cette étape ? Elle ne sera plus modifiable."
                      run={async () => {
                        await api.post(`${source}/steps/${step.id}/validate`);
                        show('Étape validée.');
                        reload();
                      }}
                    />
                  )}
                  <Link
                    className="button is-small is-quiet"
                    to={`${base}/etapes/${step.id}`}
                    aria-label={`Modifier : ${step.title}`}
                  >
                    Modifier
                  </Link>
                  {step.status === 'TODO' && (
                    <ActionButton
                      label="Supprimer"
                      about={step.title}
                      style="is-small is-danger"
                      question="Supprimer cette étape ?"
                      run={async () => {
                        await api.remove(`${source}/steps/${step.id}`);
                        show('Étape supprimée.');
                        reload();
                      }}
                    />
                  )}
                </div>
              )}
            </li>
          ))}
        </ol>
      )}
    </>
  );
}

function Meetings({ internship, role, base, source, reload }: ViewProps) {
  const { show } = useNotices();
  const editable = role === 'TEACHER' && isCurrent(internship);
  return (
    <>
      {editable && <Toolbar to={`${base}/reunions/nouveau`} label="Planifier une réunion" />}
      {internship.meetings.length === 0 && <p className="empty">Aucune réunion enregistrée.</p>}
      {internship.meetings.length > 0 && (
        <ul className="rows">
          {internship.meetings.map((meeting) => (
            <li className="with-lead" key={meeting.id}>
              <Day moment={meeting.scheduledAt} />
              <div className="row-top">
                <h3>{meeting.agenda}</h3>
                <MeetingStatusLabel status={meeting.status} />
              </div>
              <p className="muted">
                {fullDate(meeting.scheduledAt)}, {time(meeting.scheduledAt)}, {meeting.location}
              </p>
              {meeting.summary && <p>{meeting.summary}</p>}
              {editable && meeting.status !== 'CANCELLED' && (
                <div className="row-actions">
                  {meeting.past && (
                    <Link className="button is-small is-quiet" to={`${base}/reunions/${meeting.id}/compte-rendu`}>
                      {meeting.summary ? 'Modifier le compte rendu' : 'Écrire le compte rendu'}
                    </Link>
                  )}
                  {meeting.status === 'PLANNED' && (
                    <>
                      <Link
                        className="button is-small is-quiet"
                        to={`${base}/reunions/${meeting.id}`}
                        aria-label={`Modifier : ${meeting.agenda}`}
                      >
                        Modifier
                      </Link>
                      <ActionButton
                        label="Annuler"
                        about={meeting.agenda}
                        style="is-small is-danger"
                        question="Annuler cette réunion ?"
                        run={async () => {
                          await api.post(`${source}/meetings/${meeting.id}/cancel`);
                          show('Réunion annulée.');
                          reload();
                        }}
                      />
                    </>
                  )}
                </div>
              )}
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

function Observations({ internship, role, base }: ViewProps) {
  return (
    <>
      {role === 'TEACHER' && isCurrent(internship) && (
        <Toolbar to={`${base}/observations/nouveau`} label="Ajouter une remarque" />
      )}
      {internship.observations.length === 0 && <p className="empty">Aucune observation pour le moment.</p>}
      {internship.observations.length > 0 && (
        <ul className="rows">
          {internship.observations.map((observation, index) => (
            // An observation has no identifier in the API, because it never changes
            <li className="with-lead" key={index}>
              <Avatar name={observation.authorName} />
              <h3>{labels.observationType[observation.type]}</h3>
              <p>{observation.content}</p>
              <p className="muted">
                {observation.authorName}, le {longDate(observation.createdAt)}
              </p>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

function Deliverables({ internship, role, source }: ViewProps) {
  const editable = role === 'STUDENT' && isInProgress(internship);
  return (
    <>
      {editable && <Toolbar to="/etudiant/livrables/nouveau" label="Déposer un livrable" />}
      {internship.deliverables.length === 0 && <p className="empty">Aucun livrable déposé.</p>}
      {internship.deliverables.length > 0 && (
        <ul className="rows">
          {internship.deliverables.map((deliverable) => (
            <li className="with-lead" key={deliverable.id}>
              <span className="avatar">
                <Icon name="file" />
              </span>
              <div className="row-top">
                <h3>{deliverable.title}</h3>
                {deliverable.url && (
                  <a className="link" href={deliverable.url} target="_blank" rel="noopener noreferrer">
                    Ouvrir le lien
                    <Icon name="external" />
                  </a>
                )}
              </div>
              {deliverable.description && <p>{deliverable.description}</p>}
              {deliverable.file && (
                <p className="attachment">
                  <a
                    className="link"
                    href={`${source}/deliverables/${deliverable.id}/file`}
                    aria-label={`Télécharger : ${deliverable.file.name}`}
                  >
                    <Icon name="download" />
                    <span>{deliverable.file.name}</span>
                  </a>{' '}
                  <span className="muted">{fileSize(deliverable.file.size)}</span>
                </p>
              )}
              <p className="muted">Déposé le {longDate(deliverable.submittedAt)}</p>
              {editable && (
                <div className="row-actions">
                  <Link
                    className="button is-small is-quiet"
                    to={`/etudiant/livrables/${deliverable.id}`}
                    aria-label={`Modifier : ${deliverable.title}`}
                  >
                    Modifier
                  </Link>
                </div>
              )}
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

/** Name and value pairs. A value that is not known is left out. */
function Pairs({ pairs }: { pairs: [string, string | null][] }) {
  return (
    <dl>
      {pairs.map(
        ([name, value]) =>
          value && (
            <div key={name}>
              <dt>{name}</dt>
              <dd>{value}</dd>
            </div>
          ),
      )}
    </dl>
  );
}

function Facts({ internship, assignment }: { internship: Internship; assignment: ReactNode }) {
  const { summary } = internship;
  return (
    <aside className="card facts" aria-label="Informations du stage">
      <section>
        <h2>
          <Icon name="internship" />
          Le stage
        </h2>
        <Pairs
          pairs={[
            ['Période', `Du ${shortDate(summary.startDate)} au ${shortDate(summary.endDate)}`],
            ['Sujet', internship.description],
          ]}
        />
      </section>
      <section>
        <h2>
          <Icon name="student" />
          L'étudiant
        </h2>
        <Pairs
          pairs={[
            ['Nom', `${summary.studentName} (${summary.studentNumber})`],
            ['Filière', summary.program],
            ['Email', internship.studentEmail],
          ]}
        />
      </section>
      <section>
        <h2>
          <Icon name="company" />
          L'entreprise d'accueil
        </h2>
        <Pairs
          pairs={[
            ['Nom', summary.companyName],
            ['Adresse', internship.companyAddress],
            ['Contact', internship.companyContact],
            ['Email', internship.companyEmail],
          ]}
        />
      </section>
      <section>
        <h2>
          <Icon name="teacher" />
          L'encadrant
        </h2>
        {summary.supervisorName ? (
          <Pairs
            pairs={[
              ['Nom', summary.supervisorName],
              ['Département', internship.supervisorDepartment],
              ['Email', internship.supervisorEmail],
            ]}
          />
        ) : (
          <p className="muted">Aucun encadrant affecté. Il en faut un pour démarrer le stage.</p>
        )}
        {assignment}
      </section>
    </aside>
  );
}
