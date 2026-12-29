import { Link, useParams } from 'react-router';
import type { Internship, InternshipSummary, Meeting, TeacherDashboard as Dashboard } from '../../api/types';
import { useApi } from '../../api/useApi';
import { Figure } from '../../components/Figure';
import { Attention, InternshipTable } from '../../components/InternshipTable';
import { Day, Loaded, MeetingStatusLabel, PageHead } from '../../components/ui';
import { dayAndMonth, shortDate, time } from '../../format';
import { useSession } from '../../session';
import { InternshipView } from '../InternshipView';

export function TeacherDashboard() {
  const { user } = useSession();
  return (
    <Loaded request={useApi<Dashboard>('/api/teacher/dashboard')}>
      {(dashboard) => (
        <>
          <PageHead title="Tableau de bord" subtitle={user?.name} />
          <div className="figures">
            <Figure to="/enseignant/etudiants" icon="student" value={dashboard.students} label="Étudiants suivis" />
            <Figure
              to="#a-traiter"
              icon="check"
              value={dashboard.stepsToValidate}
              label="Étapes à valider"
              tone={dashboard.stepsToValidate > 0 ? 'is-warning' : 'is-good'}
            />
            <Figure
              to="#a-traiter"
              icon="clock"
              value={dashboard.lateSteps}
              label="Étapes en retard"
              tone={dashboard.lateSteps > 0 ? 'is-critical' : 'is-good'}
            />
            <Figure
              to="/enseignant/reunions"
              icon="calendar"
              value={dashboard.upcomingMeetings.length}
              label="Réunions à venir"
            />
          </div>
          <div className="columns is-half">
            <Attention
              items={dashboard.attention}
              base="/enseignant/stages"
              empty="Aucune étape à valider ni en retard."
            />
            <section className="card">
              <div className="card-head">
                <h2>Prochaines réunions</h2>
              </div>
              {dashboard.upcomingMeetings.length > 0 ? (
                <ul className="rows">
                  {dashboard.upcomingMeetings.map((meeting) => (
                    <li className="with-lead" key={meeting.id}>
                      <Day moment={meeting.scheduledAt} />
                      <Link to={`/enseignant/stages/${meeting.internshipId}?onglet=reunions`}>
                        {dayAndMonth(meeting.scheduledAt)}, {time(meeting.scheduledAt)}
                      </Link>
                      <p>{meeting.agenda}</p>
                      <p className="muted">
                        {meeting.studentName}, {meeting.location}
                      </p>
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="empty">Aucune réunion prévue.</p>
              )}
            </section>
          </div>
          <section className="card">
            <div className="card-head">
              <h2>Stages en cours</h2>
              <Link to="/enseignant/etudiants">Voir tous mes étudiants</Link>
            </div>
            {dashboard.current.length > 0 ? (
              <InternshipTable internships={dashboard.current} base="/enseignant/stages" />
            ) : (
              <p className="empty">Aucun stage en cours.</p>
            )}
          </section>
        </>
      )}
    </Loaded>
  );
}

export function MyStudents() {
  return (
    <>
      <PageHead title="Mes étudiants" subtitle="Tous les stages que vous encadrez, y compris les stages terminés" />
      <Loaded request={useApi<InternshipSummary[]>('/api/teacher/internships')}>
        {(internships) => (
          <section className="card">
            {internships.length > 0 ? (
              <InternshipTable internships={internships} base="/enseignant/stages" />
            ) : (
              <p className="empty">Aucun étudiant ne vous est affecté.</p>
            )}
          </section>
        )}
      </Loaded>
    </>
  );
}

export function MyMeetings() {
  return (
    <>
      <PageHead title="Réunions" subtitle="Réunions de suivi, de la plus récente à la plus ancienne" />
      <Loaded request={useApi<Meeting[]>('/api/teacher/meetings')}>
        {(meetings) => (
          <section className="card table-wrap">
            {meetings.length === 0 ? (
              <p className="empty">Aucune réunion enregistrée.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th scope="col">Date</th>
                    <th scope="col">Étudiant</th>
                    <th scope="col">Objet et compte rendu</th>
                    <th scope="col">Lieu</th>
                    <th scope="col">État</th>
                  </tr>
                </thead>
                <tbody>
                  {meetings.map((meeting) => (
                    <tr key={meeting.id}>
                      <td className="period">
                        <div className="person">
                          <Day moment={meeting.scheduledAt} />
                          <div>
                            <span>{shortDate(meeting.scheduledAt)}</span>
                            <span className="sub">{time(meeting.scheduledAt)}</span>
                          </div>
                        </div>
                      </td>
                      <td>
                        <Link to={`/enseignant/stages/${meeting.internshipId}?onglet=reunions`}>
                          {meeting.studentName}
                        </Link>
                      </td>
                      <td>
                        <span>{meeting.agenda}</span>
                        {meeting.summary && <span className="sub">{meeting.summary}</span>}
                      </td>
                      <td>{meeting.location}</td>
                      <td className="status-cell">
                        <MeetingStatusLabel status={meeting.status} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        )}
      </Loaded>
    </>
  );
}

export function TeacherInternship() {
  const { id } = useParams();
  const source = `/api/teacher/internships/${id}`;
  const request = useApi<Internship>(source);
  return (
    <Loaded request={request}>
      {(internship) => (
        <InternshipView
          internship={internship}
          role="TEACHER"
          base={`/enseignant/stages/${id}`}
          source={source}
          reload={request.reload}
        />
      )}
    </Loaded>
  );
}
