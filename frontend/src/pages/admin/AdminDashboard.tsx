import { Link } from 'react-router';
import { api } from '../../api/client';
import type { AdminDashboard as Dashboard, InternshipStatus, PasswordRequest } from '../../api/types';
import { useApi } from '../../api/useApi';
import { Attention, InternshipTable } from '../../components/InternshipTable';
import { ActionButton, Avatar, Bar, Loaded, PageHead } from '../../components/ui';
import { longDate, time } from '../../format';
import * as labels from '../../labels';
import { useNotices } from '../../notices';
import { Figure } from '../../components/Figure';

export function AdminDashboard() {
  const request = useApi<Dashboard>('/api/admin/dashboard');
  return (
    <Loaded request={request}>
      {(dashboard) => (
        <>
          <PageHead title="Tableau de bord" subtitle={`Stages enregistrés : ${dashboard.total}`} />
          <div className="figures">
            <Figure to="/admin/stages?status=IN_PROGRESS" icon="progress" value={dashboard.inProgress} label="Stages en cours" />
            <Figure to="/admin/stages?status=PLANNED" icon="calendar" value={dashboard.planned} label="Stages planifiés" />
            <Figure
              to="/admin/stages?unsupervised=true"
              icon="teacher"
              value={dashboard.unsupervised}
              label="Sans encadrant"
              tone={dashboard.unsupervised > 0 ? 'is-critical' : 'is-good'}
            />
            <Figure
              to="#a-traiter"
              icon="clock"
              value={dashboard.lateSteps}
              label="Étapes en retard"
              tone={dashboard.lateSteps > 0 ? 'is-critical' : 'is-good'}
            />
          </div>
          {dashboard.passwordRequests.length > 0 && (
            <PasswordRequests requests={dashboard.passwordRequests} reload={request.reload} />
          )}
          <div className="columns is-three">
            <Attention
              items={dashboard.attention}
              base="/admin/stages"
              empty="Tous les stages ont un encadrant et aucune étape n'est en retard."
            />
            <section className="card">
              <div className="card-head">
                <h2>Stages par état</h2>
              </div>
              <div className="card-body">
                <Shares counts={dashboard.byStatus as { label: InternshipStatus; count: number }[]} />
              </div>
            </section>
            <section className="card">
              <div className="card-head">
                <h2>Stages par filière</h2>
              </div>
              <div className="card-body">
                <ul className="breakdown">
                  {dashboard.byProgram.map(({ label, count }) => (
                    <li key={label}>
                      <span>{label}</span>
                      <Bar percent={(count * 100) / dashboard.total} />
                      <span className="number">{count}</span>
                    </li>
                  ))}
                </ul>
              </div>
            </section>
          </div>
          <section className="card">
            <div className="card-head">
              <h2>Stages en cours</h2>
              <Link to="/admin/stages">Voir tous les stages</Link>
            </div>
            {dashboard.current.length > 0 ? (
              <InternshipTable internships={dashboard.current} base="/admin/stages" withSupervisor />
            ) : (
              <p className="empty">Aucun stage en cours.</p>
            )}
          </section>
        </>
      )}
    </Loaded>
  );
}

/** Share of each state in all internships: one bar, then its legend with the numbers. */
function Shares({ counts }: { counts: { label: InternshipStatus; count: number }[] }) {
  const share = (label: string) => `share-${label.toLowerCase()}`;
  return (
    <div className="shares">
      <div className="shares-bar" aria-hidden="true">
        {counts.map(
          ({ label, count }) => count > 0 && <span key={label} className={share(label)} style={{ flexGrow: count }} />,
        )}
      </div>
      <ul>
        {counts.map(({ label, count }) => (
          <li key={label}>
            <span className={`swatch ${share(label)}`} aria-hidden="true" />
            <span>{labels.internshipStatus[label]}</span>
            <span className="number">{count}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

function PasswordRequests({ requests, reload }: { requests: PasswordRequest[]; reload: () => void }) {
  const { show } = useNotices();
  return (
    <section className="card">
      <div className="card-head">
        <h2>Mots de passe oubliés</h2>
        <span className="count">{requests.length}</span>
      </div>
      <ul className="rows">
        {requests.map((request) => (
          <li className="with-lead" key={request.userId}>
            <Avatar name={request.name} />
            <div className="row-top">
              <Link
                to={`/admin/${request.role === 'TEACHER' ? 'enseignants' : 'etudiants'}/${request.userId}#mot-de-passe`}
              >
                {request.name}
              </Link>
              <ActionButton
                label="Ignorer"
                about={request.name}
                style="is-quiet"
                run={async () => {
                  await api.remove(`/api/admin/password-requests/${request.userId}`);
                  show('Demande ignorée. Le mot de passe actuel reste valable.');
                  reload();
                }}
              />
            </div>
            <p className="muted">
              {request.email}, demandé le {longDate(request.requestedAt)} à {time(request.requestedAt)}
            </p>
          </li>
        ))}
      </ul>
    </section>
  );
}
